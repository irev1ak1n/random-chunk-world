package dev.randomchunk.mod;

import dev.randomchunk.core.BlockKind;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.ChunkPass;
import dev.randomchunk.core.ChunkPlan;
import dev.randomchunk.core.Material;
import dev.randomchunk.core.config.ModConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.EnumSet;

/**
 * Changes a chunk that is already generated. The chunk pass runs on an in-memory copy; the changes are then written
 * a few thousand per tick, after a journal of the old blocks is saved, so a crash or stop rolls the chunk back.
 * Block entities are never touched, which also means no item can be lost or duplicated.
 */
final class LiveEdit {
    static final int BATCH = 4096;
    static final int HISTORY = 8;
    private static final int QUEUE = 4;
    private static final String END = "minecraft:the_end";

    /** One finished or running edit: the chunk, the blocks before and after, and what to restore on undo. */
    record Entry(String dimension, int chunkX, int chunkZ, int minY, int[] positions, int[] before, int[] after,
                 String oldMark, String newMark, String oldOverride, String description) {
    }

    private static final class Job {
        final Entry entry;
        final boolean undo;
        final CommandSourceStack source;
        final ServerLevel level;
        int next;
        int applied;
        int skipped;
        boolean journaled;

        Job(Entry entry, boolean undo, CommandSourceStack source, ServerLevel level) {
            this.entry = entry;
            this.undo = undo;
            this.source = source;
            this.level = level;
        }
    }

    private static final ArrayDeque<Job> QUEUED = new ArrayDeque<>();
    private static final ArrayDeque<Entry> HISTORY_STACK = new ArrayDeque<>();
    private static Job current;

    private LiveEdit() {
    }

    // ---- preparing -------------------------------------------------------------------------------------------------

    /** The reason this chunk may not become this material, or null. Neighbours that exist count as they are. */
    static String unsafe(ServerLevel level, ServerRuntime.Generation generation, ChunkPlan chunks, Material target,
                         int chunkX, int chunkZ) {
        ModConfig config = generation.config();
        String dimension = Compat.dimensionId(level);
        Category category = target.category();
        if (dimension.equals(END) && config.endCentre() && chunkX >= -1 && chunkX <= 0 && chunkZ >= -1 && chunkZ <= 0
                && !category.isPlainSolid()) {
            return "the four chunks around the End's centre must stay solid (protection.endCentralChunks)";
        }
        if (!category.isPlainSolid()) {
            for (ServerPlayer player : level.players()) {
                BlockPos at = player.blockPosition();
                if ((at.getX() >> 4) == chunkX && (at.getZ() >> 4) == chunkZ && !player.isSpectator()) {
                    return player.getName().getString() + " is standing in this chunk; " + category.key()
                            + " would drop or burn them. Move away first";
                }
            }
        }
        if (chunks.adjacency().enabled() && chunks.adjacency().restricts(category)) {
            int reach = chunks.adjacency().reach();
            for (int dx = -reach + 1; dx < reach; dx++) {
                for (int dz = -reach + 1; dz < reach; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    Category other = categoryAt(level, generation, chunks, chunkX + dx, chunkZ + dz);
                    if (chunks.adjacency().conflicts(category, other, dx, dz)) {
                        return "the chunk at " + (chunkX + dx) + ", " + (chunkZ + dz) + " is a " + other.key()
                                + " chunk and may not be this close to a " + category.key() + " chunk";
                    }
                }
            }
        }
        return null;
    }

    private static Category categoryAt(ServerLevel level, ServerRuntime.Generation generation, ChunkPlan chunks, int x, int z) {
        LevelChunk loaded = level.getChunkSource().getChunkNow(x, z);
        if (loaded != null) {
            String mark = ChunkMarks.get(loaded);
            if (mark != null) {
                for (Material material : chunks.materials()) {
                    if (material.id().equals(mark)) {
                        return material.category();
                    }
                }
                int index = generation.catalog().index(mark);
                if (index >= 0) {
                    return Category.COMMON;
                }
            }
        }
        return chunks.assign(x, z).category();
    }

    /** What the pass would change in a loaded chunk, or an explanation why it may not. */
    record Prepared(LiveChunkView.Changes changes, int shielded, ChunkPass.Result result, String refusal) {
        static Prepared refused(String why) {
            return new Prepared(null, 0, null, why);
        }
    }

    static Prepared prepare(ServerLevel level, ServerRuntime.Generation generation, ChunkPlan chunks, Material target,
                            LevelChunk chunk) {
        ModConfig config = generation.config();
        BlockCatalog catalog = generation.catalog();
        int chunkX = PosCompat.x(chunk.getPos());
        int chunkZ = PosCompat.z(chunk.getPos());
        String why = unsafe(level, generation, chunks, target, chunkX, chunkZ);
        if (why != null) {
            return Prepared.refused(why);
        }
        int shield = catalog.index("minecraft:barrier");
        if (shield < 0 || catalog.kinds()[shield] != BlockKind.KEEP) {
            return Prepared.refused("this version has no block to shield block entities with");
        }
        Zones.Found found = Zones.find(level, chunk, config, (x, z) -> level.getChunk(x, z));
        if (found.village() && config.rerollNaturalHazards() && ChunkProcessor.killsVillagers(target)) {
            return Prepared.refused("a village is here and " + target.id() + " would kill its villagers");
        }
        LiveChunkView view = new LiveChunkView(chunk, catalog, shield);
        if (target.category() == Category.TNT && config.rerollNaturalHazards()
                && ChunkPass.contains(view, catalog.kinds(), BlockKind.LAVA)) {
            return Prepared.refused("the chunk holds natural lava, which would ignite TNT");
        }
        ChunkPass.Job job = new ChunkPass.Job(target.index(),
                ChunkProcessor.supportingBlock(catalog, chunks, chunkX, chunkZ), target.category(), catalog.kinds(),
                config.preserveNaturalWater(), config.preserveNaturalLava(), config.voidRemovesBedrock(),
                config.keepContainers(), catalog.air(), 0,
                new int[]{neighbour(level, catalog, chunks, chunkX - 1, chunkZ), neighbour(level, catalog, chunks, chunkX + 1, chunkZ),
                        neighbour(level, catalog, chunks, chunkX, chunkZ - 1), neighbour(level, catalog, chunks, chunkX, chunkZ + 1)},
                found.zones(), found.pillars(), config.vegetation(), ChunkProcessor.holdsNothingUp(target));
        ChunkPass.Result result = ChunkPass.run(job, view);
        return new Prepared(view.changes(), view.shielded(), result, null);
    }

    private static int neighbour(ServerLevel level, BlockCatalog catalog, ChunkPlan chunks, int x, int z) {
        LevelChunk loaded = level.getChunkSource().getChunkNow(x, z);
        String mark = loaded == null ? null : ChunkMarks.get(loaded);
        int index = mark == null ? -1 : catalog.index(mark);
        return index >= 0 ? index : chunks.assign(x, z).index();
    }

    // ---- queue ----------------------------------------------------------------------------------------------------

    /** Queues the changes; false if too many edits are already waiting. */
    static boolean enqueue(CommandSourceStack source, ServerLevel level, Entry entry, boolean undo) {
        if (QUEUED.size() + (current == null ? 0 : 1) >= QUEUE) {
            return false;
        }
        QUEUED.add(new Job(entry, undo, source, level));
        return true;
    }

    static int waiting() {
        return QUEUED.size() + (current == null ? 0 : 1);
    }

    static Entry popHistory() {
        return HISTORY_STACK.pollLast();
    }

    static int historySize() {
        return HISTORY_STACK.size();
    }

    static void tick(MinecraftServer server) {
        if (current == null) {
            current = QUEUED.poll();
            if (current == null) {
                return;
            }
        }
        Job job = current;
        try {
            if (!job.journaled) {
                writeJournal(server, job.entry);
                job.journaled = true;
            }
            step(job);
            if (job.next >= job.entry.positions().length) {
                finish(server, job);
                current = null;
            }
        } catch (RuntimeException | IOException e) {
            RandomChunkWorld.LOGGER.error("live chunk edit failed, rolling it back", e);
            rollback(server, job);
            job.source.sendFailure(Component.literal("The edit failed and was rolled back: " + e.getMessage()));
            current = null;
        }
    }

    private static BlockState state(int id) {
        return Block.BLOCK_STATE_REGISTRY.byId(id);
    }

    private static boolean opaque(BlockState state) {
        return state.canOcclude() && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private static void step(Job job) {
        Entry entry = job.entry;
        LevelChunk chunk = job.level.getChunk(entry.chunkX(), entry.chunkZ());
        LevelChunkSection[] sections = chunk.getSections();
        int end = Math.min(job.next + BATCH, entry.positions().length);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (LevelChunkSection section : sections) {
            section.acquire();
        }
        try {
            for (int i = job.next; i < end; i++) {
                int packed = entry.positions()[i];
                int x = packed & 15;
                int z = (packed >> 4) & 15;
                int y = packed >> 8;
                BlockState expect = state(job.undo ? entry.after()[i] : entry.before()[i]);
                BlockState want = state(job.undo ? entry.before()[i] : entry.after()[i]);
                LevelChunkSection section = sections[y >> 4];
                BlockState now = section.getBlockState(x, y & 15, z);
                // Whoever changed this block meanwhile, a player or the world, keeps their change.
                if (now != expect) {
                    job.skipped++;
                    continue;
                }
                section.setBlockState(x, y & 15, z, want, false);
                pos.set((entry.chunkX() << 4) + x, entry.minY() + y, (entry.chunkZ() << 4) + z);
                job.level.getChunkSource().blockChanged(pos);
                if (!(opaque(now) && opaque(want) && now.getLightEmission() == want.getLightEmission())) {
                    job.level.getChunkSource().getLightEngine().checkBlock(pos);
                }
                job.applied++;
            }
        } finally {
            for (LevelChunkSection section : sections) {
                section.release();
            }
        }
        job.next = end;
        ChunkCompat.markUnsaved(chunk);
    }

    private static void finish(MinecraftServer server, Job job) {
        Entry entry = job.entry;
        LevelChunk chunk = job.level.getChunk(entry.chunkX(), entry.chunkZ());
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.MOTION_BLOCKING,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE));
        String mark = job.undo ? entry.oldMark() : entry.newMark();
        if (mark != null) {
            ChunkMarks.set(chunk, mark);
        }
        ChunkCompat.markUnsaved(chunk);
        deleteJournal(server);
        if (!job.undo) {
            HISTORY_STACK.addLast(entry);
            while (HISTORY_STACK.size() > HISTORY) {
                HISTORY_STACK.pollFirst();
            }
        }
        String text = (job.undo ? "Undone: " : "Done: ") + entry.description() + ". " + job.applied + " blocks changed"
                + (job.skipped > 0 ? ", " + job.skipped + " left alone because they had changed since" : "") + ".";
        job.source.sendSuccess(() -> Component.literal(text), true);
    }

    /** Puts back every block this job already changed. */
    private static void rollback(MinecraftServer server, Job job) {
        Entry entry = job.entry;
        LevelChunk chunk = job.level.getChunk(entry.chunkX(), entry.chunkZ());
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int limit = Math.min(job.next, entry.positions().length);
        for (int i = 0; i < limit; i++) {
            restore(job.level, chunk, sections, entry, i, job.undo, pos);
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.MOTION_BLOCKING,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE));
        ChunkCompat.markUnsaved(chunk);
        deleteJournal(server);
    }

    private static void restore(ServerLevel level, LevelChunk chunk, LevelChunkSection[] sections, Entry entry, int i,
                                boolean undo, BlockPos.MutableBlockPos pos) {
        int packed = entry.positions()[i];
        int x = packed & 15;
        int z = (packed >> 4) & 15;
        int y = packed >> 8;
        BlockState applied = state(undo ? entry.before()[i] : entry.after()[i]);
        BlockState original = state(undo ? entry.after()[i] : entry.before()[i]);
        LevelChunkSection section = sections[y >> 4];
        if (section.getBlockState(x, y & 15, z) == applied) {
            section.setBlockState(x, y & 15, z, original, false);
            pos.set((entry.chunkX() << 4) + x, entry.minY() + y, (entry.chunkZ() << 4) + z);
            level.getChunkSource().blockChanged(pos);
            level.getChunkSource().getLightEngine().checkBlock(pos);
        }
    }

    /** Called when the server is stopping: an unfinished edit is rolled back so no chunk is left half done. */
    static void shutdown(MinecraftServer server) {
        if (current != null) {
            rollback(server, current);
            current = null;
        }
        QUEUED.clear();
        HISTORY_STACK.clear();
    }

    // ---- journal --------------------------------------------------------------------------------------------------

    private static Path journal(MinecraftServer server) {
        return WorldFiles.dir(server).resolve("journal.bin");
    }

    private static void writeJournal(MinecraftServer server, Entry entry) throws IOException {
        Path temp = journal(server).resolveSibling("journal.tmp");
        try (DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(temp)))) {
            out.writeUTF(entry.dimension());
            out.writeInt(entry.chunkX());
            out.writeInt(entry.chunkZ());
            out.writeInt(entry.minY());
            out.writeUTF(entry.oldMark() == null ? "" : entry.oldMark());
            out.writeInt(entry.positions().length);
            for (int i = 0; i < entry.positions().length; i++) {
                out.writeInt(entry.positions()[i]);
                out.writeInt(entry.before()[i]);
                out.writeInt(entry.after()[i]);
            }
        }
        Files.move(temp, journal(server), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static void deleteJournal(MinecraftServer server) {
        try {
            Files.deleteIfExists(journal(server));
        } catch (IOException e) {
            RandomChunkWorld.LOGGER.error("could not delete the edit journal: {}", e.toString());
        }
    }

    /** After a crash: puts back the blocks of an edit that did not finish. */
    static void recover(MinecraftServer server) {
        Path file = journal(server);
        if (!Files.exists(file)) {
            return;
        }
        try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(Files.newInputStream(file)))) {
            String dimension = in.readUTF();
            int chunkX = in.readInt();
            int chunkZ = in.readInt();
            int minY = in.readInt();
            String mark = in.readUTF();
            int count = in.readInt();
            int[] positions = new int[count];
            int[] before = new int[count];
            int[] after = new int[count];
            for (int i = 0; i < count; i++) {
                positions[i] = in.readInt();
                before[i] = in.readInt();
                after[i] = in.readInt();
            }
            ServerLevel level = null;
            for (ServerLevel candidate : server.getAllLevels()) {
                if (Compat.dimensionId(candidate).equals(dimension)) {
                    level = candidate;
                }
            }
            if (level == null) {
                RandomChunkWorld.LOGGER.error("edit journal names unknown dimension {}", dimension);
                return;
            }
            Entry entry = new Entry(dimension, chunkX, chunkZ, minY, positions, before, after,
                    mark.isEmpty() ? null : mark, null, null, "recovery");
            LevelChunk chunk = level.getChunk(chunkX, chunkZ);
            LevelChunkSection[] sections = chunk.getSections();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < count; i++) {
                restore(level, chunk, sections, entry, i, false, pos);
            }
            Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.MOTION_BLOCKING,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE));
            if (entry.oldMark() != null) {
                ChunkMarks.set(chunk, entry.oldMark());
            }
            ChunkCompat.markUnsaved(chunk);
            RandomChunkWorld.LOGGER.warn("rolled back an unfinished chunk edit at {}, {} in {}", chunkX, chunkZ, dimension);
        } catch (IOException | RuntimeException e) {
            RandomChunkWorld.LOGGER.error("could not read the edit journal {}", file, e);
            return;
        }
        deleteJournal(server);
    }

}
