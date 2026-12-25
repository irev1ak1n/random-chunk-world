package dev.randomchunk.mod;

import dev.randomchunk.core.BlockKind;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.ChunkPass;
import dev.randomchunk.core.ChunkPlan;
import dev.randomchunk.core.FluidMode;
import dev.randomchunk.core.Material;
import dev.randomchunk.core.config.ModConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumSet;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Runs on a chunk worker after neighbours have placed their features and before lighting. */
public final class ChunkProcessor {
    private static final int MAX_LOGGED_FAILURES = 10;
    private static final AtomicInteger LOGGED_FAILURES = new AtomicInteger();

    private ChunkProcessor() {
    }

    public static void process(ServerLevel level, Zones.StartChunks starts, ChunkAccess chunk) {
        ServerRuntime runtime = RandomChunkWorld.runtime();
        if (runtime == null) {
            return;
        }
        // Full, upgraded and already processed chunks must never change.
        if (!(chunk instanceof ProtoChunk proto) || chunk instanceof ImposterProtoChunk
                || Pipeline.isPastGeneration(chunk)) {
            return;
        }
        if (UpgradeCompat.isFromOlderWorld(proto) || ChunkMarks.get(proto) != null) {
            runtime.stats().recordSkipped();
            return;
        }
        try {
            ServerRuntime.Generation generation = runtime.generation();
            Optional<ServerRuntime.Plan> plan = generation.plan(level);
            if (plan.isEmpty() || plan.get().chunks() == null) {
                return;
            }
            ModConfig config = generation.config();
            BlockCatalog catalog = generation.catalog();
            ChunkPlan chunks = plan.get().chunks();
            int chunkX = PosCompat.x(chunk.getPos());
            int chunkZ = PosCompat.z(chunk.getPos());
            ChunkPlan.Decision decision = chunks.decide(chunkX, chunkZ);
            Material material = decision.result();
            if (decision.outcome() == ChunkPlan.Outcome.MOVED_BY_ADJACENCY) {
                runtime.stats().recordRejected(decision.drawn().category(), false);
            }

            long start = System.nanoTime();
            Zones.Found found = Zones.find(level, chunk, config, starts);
            if (found.village() && config.rerollNaturalHazards() && decision.outcome() != ChunkPlan.Outcome.FORCED
                    && killsVillagers(material)) {
                // Villagers freeze in powder snow, burn in lava and fall through void.
                runtime.stats().recordVillage(material.category());
                material = chunks.safeAlternative(chunkX, chunkZ);
            }
            ChunkPass.Job job = new ChunkPass.Job(material.index(), supportingBlock(catalog, chunks, chunkX, chunkZ),
                    material.category(), catalog.kinds(),
                    config.preserveNaturalWater(), config.preserveNaturalLava(), config.voidRemovesBedrock(),
                    config.keepContainers(), catalog.air(), fluidBudget(config, Compat.dimensionId(level)),
                    new int[]{chunks.assign(chunkX - 1, chunkZ).index(), chunks.assign(chunkX + 1, chunkZ).index(),
                            chunks.assign(chunkX, chunkZ - 1).index(), chunks.assign(chunkX, chunkZ + 1).index()},
                    found.zones(), found.pillars(), config.vegetation(), holdsNothingUp(material));

            if (config.debugLogging()) {
                int marked = 0;
                for (it.unimi.dsi.fastutil.shorts.ShortList list : proto.getPostProcessing()) {
                    marked += list == null ? 0 : list.size();
                }
                RandomChunkWorld.LOGGER.info("chunk {} arrives with {} fluid ticks and {} postprocess marks",
                        chunk.getPos(), proto.getFluidTicks().count(), marked);
            }

            // Marked before writing so a chunk saved mid-pass is never processed twice.
            ChunkMarks.set(proto, material.id());
            ChunkPass.Result result;
            try (McChunkView view = new McChunkView(proto, catalog, level.getGameTime())) {
                if (material.category() == Category.TNT && config.rerollNaturalHazards()
                        && decision.outcome() != ChunkPlan.Outcome.FORCED
                        && ChunkPass.contains(view, catalog.kinds(), BlockKind.LAVA)) {
                    // Lava next to TNT would ignite it, and natural lava has to stay where it is.
                    runtime.stats().recordRejected(Category.TNT, true);
                    material = chunks.safeAlternative(chunkX, chunkZ);
                    job = new ChunkPass.Job(material.index(), job.safeTarget(), material.category(), job.kinds(),
                            job.preserveWater(), job.preserveLava(), job.voidRemovesBedrock(), job.keepContainers(),
                            job.air(), job.fluidBudget(), job.neighbourBlocks(), job.zones(), job.pillars(),
                            job.vegetation(), holdsNothingUp(material));
                    ChunkMarks.set(proto, material.id());
                }
                if (config.fluidModeFor(Compat.dimensionId(level)) != FluidMode.NATURAL) {
                    view.quietFluids();
                }
                result = ChunkPass.run(job, view);
            } finally {
                // In finally so heightmaps match the blocks even after a failure.
                Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.MOTION_BLOCKING,
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR,
                        Heightmap.Types.WORLD_SURFACE));
                ChunkCompat.markUnsaved(chunk);
            }
            long elapsed = System.nanoTime() - start;
            runtime.stats().record(material.category(), result, elapsed);
            if (config.debugLogging()) {
                RandomChunkWorld.LOGGER.info("chunk {} in {} is {} ({}): {} of {} blocks changed, {} kept, {} fluid ticks, {} us",
                        chunk.getPos(), Compat.dimensionId(level), material.id(), material.category().key(),
                        result.replaced(), result.examined(), result.kept(), result.fluidTicks(), elapsed / 1000);
            }
        } catch (RuntimeException e) {
            // One bad chunk must not take the server down.
            runtime.stats().recordFailure();
            if (LOGGED_FAILURES.getAndIncrement() < MAX_LOGGED_FAILURES) {
                RandomChunkWorld.LOGGER.error("could not process chunk {}", chunk.getPos(), e);
            }
        }
    }

    // The solid block structure walls become in unsafe chunks; leaves are never used, they hold nothing up.
    private static int supportingBlock(BlockCatalog catalog, ChunkPlan chunks, int chunkX, int chunkZ) {
        int index = chunks.safeAlternative(chunkX, chunkZ).index();
        return catalog.id(index).endsWith("_leaves") ? catalog.index("minecraft:stone") : index;
    }

    // Ladders, torches and doors beside leaves would fall off when the chunk settles.
    private static boolean holdsNothingUp(Material material) {
        return material.id().endsWith("_leaves");
    }

    private static boolean killsVillagers(Material material) {
        return material.category() == Category.LAVA || material.category() == Category.VOID
                || material.id().equals("minecraft:powder_snow");
    }

    static int fluidBudget(ModConfig config, String dimension) {
        return switch (config.fluidModeFor(dimension)) {
            case NATURAL, AUTO -> 1 << 20;
            case CONTROLLED -> config.fluidBudget();
            case CONTAINED -> 0;
        };
    }
}
