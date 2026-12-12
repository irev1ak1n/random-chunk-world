package dev.randomchunk.core;

import java.util.List;

/** Turns one generated chunk into its assigned material in a single bottom-up pass. */
public final class ChunkPass {
    private ChunkPass() {
    }

    /**
     * @param always  true for boxes that are kept whatever the chunk is made of
     *                (crystal bedrock); false for boxes that only keep their solid blocks
     *                when the chunk could not hold them up (portal rooms in void chunks)
     */
    public record Zone(Box box, boolean always) {
    }

    /**
     * @param kinds           {@link BlockKind} of every block, by registry index
     * @param neighbourBlocks material of the -x, +x, -z and +z chunks, to find fluid edges
     * @param fluidBudget     how many fluid blocks may be given a flow tick; 0 for none
     */
    public record Job(int target, Category category, byte[] kinds, boolean replaceFluids,
                      boolean voidRemovesBedrock, boolean keepContainers, int air, int fluidBudget,
                      int[] neighbourBlocks, List<Zone> zones, List<Pillar> pillars, int shellFallback) {
    }

    public record Result(int examined, int replaced, int kept, int fluidTicks) {
        public static final Result NONE = new Result(0, 0, 0, 0);
    }

    public static Result run(Job job, ChunkView chunk) {
        int baseX = chunk.chunkX() << 4;
        int baseZ = chunk.chunkZ() << 4;
        Zone[] zones = job.zones().stream().filter(z -> z.box().intersectsChunk(chunk.chunkX(), chunk.chunkZ()))
                .toArray(Zone[]::new);
        Pillar[] pillars = job.pillars().stream().filter(p -> p.intersectsChunk(chunk.chunkX(), chunk.chunkZ()))
                .toArray(Pillar[]::new);
        boolean supportsLost = job.category().removesSupport();
        boolean isVoid = job.category() == Category.VOID;
        int target = isVoid ? job.air() : job.target();

        int examined = 0;
        int replaced = 0;
        int kept = 0;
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
                    if (kind == BlockKind.BEDROCK && !(isVoid && job.voidRemovesBedrock())) {
                        continue;
                    }
                    if (kind == BlockKind.CONTAINER && job.keepContainers()) {
                        continue;
                    }
                    if (kind == BlockKind.FLUID && !job.replaceFluids()) {
                        continue;
                    }
                    int worldX = baseX + x;
                    int worldZ = baseZ + z;
                    int block = target;
                    if (zoneKeeps(zones, worldX, y, worldZ, supportsLost, kind)) {
                        kept++;
                        continue;
                    }
                    if (pillars.length > 0) {
                        if (inCore(pillars, worldX, y, worldZ)) {
                            kept++;
                            continue;
                        }
                        // An explosive shell around the crystals could chain-detonate them.
                        if (job.category() == Category.TNT) {
                            kept++;
                            continue;
                        }
                    }
                    if (block != original) {
                        chunk.set(x, y, z, block);
                        replaced++;
                    }
                }
            }
        }
        int ticks = job.category().isFluid() && job.fluidBudget() > 0 ? scheduleFluids(job, chunk) : 0;
        return new Result(examined, replaced, kept, ticks);
    }

    private static boolean zoneKeeps(Zone[] zones, int x, int y, int z, boolean supportsLost, byte kind) {
        for (Zone zone : zones) {
            if (!zone.box().contains(x, y, z)) {
                continue;
            }
            if (zone.always()) {
                return true;
            }
            // Portal-room lava stays; other blocks stay only if the chunk could not hold them up.
            if (kind == BlockKind.FLUID || supportsLost) {
                return true;
            }
        }
        return false;
    }

    private static boolean inCore(Pillar[] pillars, int x, int y, int z) {
        for (Pillar pillar : pillars) {
            if (pillar.isCore(x, y, z)) {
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
        return kind == BlockKind.AIR || kind == BlockKind.FLUID && chunk.get(x, y, z) != job.target();
    }
}
