package dev.randomchunk.core;

import java.util.List;

/** Turns one generated chunk into its assigned material in a single bottom-up pass. */
public final class ChunkPass {
    private ChunkPass() {
    }

    /** What a protected box does to the blocks inside it. */
    public enum ZoneMode {
        /** Everything stays, whatever the chunk is made of (crystal bedrock). */
        ALWAYS,
        /** Solid blocks stay only where the chunk could not hold them up (portal rooms in void chunks). */
        ROOM,
        /** Shaped and functional blocks stay; full blocks get a safe solid material in unsafe chunks. */
        FUNCTIONAL,
        /** The structure is left as vanilla generated it. */
        VANILLA
    }

    public record Zone(Box box, ZoneMode mode) {
    }

    /**
     * @param target          block the chunk is made of
     * @param safeTarget      solid block used for structure geometry when the chunk is not plain solid
     * @param kinds           {@link BlockKind} of every block, by registry index
     * @param neighbourBlocks material of the -x, +x, -z and +z chunks, to find fluid edges
     * @param fluidBudget     how many fluid blocks may be given a flow tick; 0 for none
     * @param weakSupport     the chunk's blocks are solid but cannot hold up attached blocks (leaves)
     */
    public record Job(int target, int safeTarget, Category category, byte[] kinds, boolean preserveWater,
                      boolean preserveLava, boolean voidRemovesBedrock, boolean keepContainers, int air,
                      int fluidBudget, int[] neighbourBlocks, List<Zone> zones, List<Pillar> pillars,
                      Vegetation vegetation, boolean weakSupport) {
        /** A job for a chunk whose blocks can hold up ladders, torches and doors. */
        public Job(int target, int safeTarget, Category category, byte[] kinds, boolean preserveWater,
                   boolean preserveLava, boolean voidRemovesBedrock, boolean keepContainers, int air,
                   int fluidBudget, int[] neighbourBlocks, List<Zone> zones, List<Pillar> pillars,
                   Vegetation vegetation) {
            this(target, safeTarget, category, kinds, preserveWater, preserveLava, voidRemovesBedrock,
                    keepContainers, air, fluidBudget, neighbourBlocks, zones, pillars, vegetation, false);
        }
    }

    public record Result(int examined, int replaced, int kept, int fluidTicks, int protectedBlocks) {
        public static final Result NONE = new Result(0, 0, 0, 0, 0);
    }

    private static final int PASS = 0;
    private static final int KEEP = 1;
    private static final int SAFE = 2;

    /** True if the chunk holds at least one block of this kind. */
    public static boolean contains(ChunkView chunk, byte[] kinds, byte kind) {
        for (int y = chunk.minY(); y < chunk.maxY(); y++) {
            if ((y & 15) == 0 && chunk.isSectionEmpty(y)) {
                y += 15;
                continue;
            }
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (kinds[chunk.get(x, y, z)] == kind) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static Result run(Job job, ChunkView chunk) {
        int baseX = chunk.chunkX() << 4;
        int baseZ = chunk.chunkZ() << 4;
        Zone[] zones = job.zones().stream().filter(z -> z.box().intersectsChunk(chunk.chunkX(), chunk.chunkZ()))
                .toArray(Zone[]::new);
        Pillar[] pillars = job.pillars().stream().filter(p -> p.intersectsChunk(chunk.chunkX(), chunk.chunkZ()))
                .toArray(Pillar[]::new);
        Category category = job.category();
        boolean supportsLost = category.removesSupport();
        boolean isVoid = category == Category.VOID;
        boolean plain = category.isPlainSolid();
        int target = isVoid ? job.air() : job.target();

        int examined = 0;
        int replaced = 0;
        int kept = 0;
        int protectedBlocks = 0;
        for (int y = chunk.minY(); y < chunk.maxY(); y++) {
            if ((y & 15) == 0 && chunk.isSectionEmpty(y)) {
                y += 15;
                continue;
            }
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    int original = chunk.get(x, y, z);
                    byte kind = job.kinds()[original];
                    if (kind == BlockKind.AIR || kind == BlockKind.KEEP) {
                        continue;
                    }
                    examined++;
                    int worldX = baseX + x;
                    int worldZ = baseZ + z;
                    int block = target;

                    if (kind == BlockKind.BEDROCK && !(isVoid && job.voidRemovesBedrock())) {
                        continue;
                    }
                    if (kind == BlockKind.CONTAINER && job.keepContainers()) {
                        continue;
                    }
                    if (kind == BlockKind.FLUID || kind == BlockKind.LAVA) {
                        if (keepsFluid(job, kind)) {
                            continue;
                        }
                    } else if (kind == BlockKind.PLANT && !supportsLost) {
                        if (job.vegetation() == Vegetation.KEEP) {
                            continue;
                        }
                        if (job.vegetation() == Vegetation.REMOVE) {
                            block = job.air();
                        }
                    }

                    int action = zones.length == 0 ? PASS : inZones(zones, worldX, y, worldZ, kind, supportsLost, job);
                    if (action == KEEP) {
                        kept++;
                        if (kind == BlockKind.SHAPED) {
                            protectedBlocks++;
                        }
                        continue;
                    }
                    if (action == SAFE && (!plain || job.weakSupport()) && block == target && !(kind == BlockKind.FLUID
                            || kind == BlockKind.LAVA)) {
                        block = job.safeTarget();
                    }
                    if (pillars.length > 0) {
                        if (inTower(pillars, worldX, y, worldZ)) {
                            kept++;
                            continue;
                        }
                        // An explosive shell around the crystals could chain-detonate them.
                        if (category == Category.TNT) {
                            kept++;
                            continue;
                        }
                    }
                    // A waterlogged block was part of natural water; its water stays when the block goes.
                    if (block != original && job.preserveWater() && (kind == BlockKind.SHAPED || kind == BlockKind.PLANT)) {
                        int water = chunk.waterOf(x, y, z);
                        if (water >= 0) {
                            block = water;
                        }
                    }
                    if (block != original) {
                        chunk.set(x, y, z, block);
                        replaced++;
                    }
                }
            }
        }
        int ticks = category.isFluid() && job.fluidBudget() > 0 ? scheduleFluids(job, chunk) : 0;
        return new Result(examined, replaced, kept, ticks, protectedBlocks);
    }

    // Natural water and lava stay in every kind of chunk, void, water and lava chunks included.
    private static boolean keepsFluid(Job job, byte kind) {
        return kind == BlockKind.FLUID ? job.preserveWater() : job.preserveLava();
    }

    // The strongest action of every box that contains the block.
    private static int inZones(Zone[] zones, int x, int y, int z, byte kind, boolean supportsLost, Job job) {
        int action = PASS;
        for (Zone zone : zones) {
            // Some pieces place fences and rails one block above their own box.
            boolean above = kind == BlockKind.SHAPED && zone.mode() == ZoneMode.FUNCTIONAL
                    && zone.box().contains(x, y - 1, z);
            if (!zone.box().contains(x, y, z) && !above) {
                continue;
            }
            switch (zone.mode()) {
                case ALWAYS, VANILLA -> {
                    return KEEP;
                }
                case ROOM -> {
                    // Portal-room lava stays; other blocks stay only if the chunk could not hold them up.
                    if (kind == BlockKind.FLUID || kind == BlockKind.LAVA || supportsLost) {
                        return KEEP;
                    }
                }
                case FUNCTIONAL -> {
                    if (kind == BlockKind.SHAPED || kind == BlockKind.PLANT && job.vegetation() != Vegetation.REMOVE
                            && !supportsLost) {
                        return KEEP;
                    }
                    if (kind == BlockKind.REPLACE) {
                        action = SAFE;
                    }
                }
            }
        }
        return action;
    }

    private static boolean inTower(Pillar[] pillars, int x, int y, int z) {
        for (Pillar pillar : pillars) {
            if (pillar.contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    // Writing sections directly schedules nothing, so exposed fluid blocks are given one tick each.
    private static int scheduleFluids(Job job, ChunkView chunk) {
        int scheduled = 0;
        int target = job.target();
        int[] edges = job.neighbourBlocks();
        for (int y = chunk.maxY() - 1; y >= chunk.minY() && scheduled < job.fluidBudget(); y--) {
            if ((y & 15) == 15 && chunk.isSectionEmpty(y - 15)) {
                y -= 15;
                continue;
            }
            for (int z = 0; z < 16 && scheduled < job.fluidBudget(); z++) {
                for (int x = 0; x < 16; x++) {
                    if (chunk.get(x, y, z) != target || !isExposed(job, chunk, edges, x, y, z)) {
                        continue;
                    }
                    // Staggered so a large chunk does not spend one server tick on all of it.
                    chunk.scheduleFluidTick(x, y, z, 1 + scheduled / 128);
                    scheduled++;
                    if (scheduled >= job.fluidBudget()) {
                        break;
                    }
                }
            }
        }
        return scheduled;
    }

    private static boolean isExposed(Job job, ChunkView chunk, int[] edges, int x, int y, int z) {
        return open(job, chunk, x, y + 1, z, edges) || open(job, chunk, x, y - 1, z, edges)
                || open(job, chunk, x - 1, y, z, edges) || open(job, chunk, x + 1, y, z, edges)
                || open(job, chunk, x, y, z - 1, edges) || open(job, chunk, x, y, z + 1, edges);
    }

    private static boolean open(Job job, ChunkView chunk, int x, int y, int z, int[] edges) {
        if (y < chunk.minY() || y >= chunk.maxY()) {
            return false;
        }
        boolean outside = x < 0 || x > 15 || z < 0 || z > 15;
        if (outside) {
            // The neighbour's terrain is not known yet, so a different material counts as open.
            int material = x < 0 ? edges[0] : x > 15 ? edges[1] : z < 0 ? edges[2] : edges[3];
            return material != job.target();
        }
        byte kind = job.kinds()[chunk.get(x, y, z)];
        return kind == BlockKind.AIR || (kind == BlockKind.FLUID || kind == BlockKind.LAVA)
                && chunk.get(x, y, z) != job.target();
    }
}
