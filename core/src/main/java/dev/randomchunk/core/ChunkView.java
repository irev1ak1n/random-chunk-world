package dev.randomchunk.core;

/** Local x and z are 0..15; y is a world coordinate. */
public interface ChunkView {
    int chunkX();

    int chunkZ();

    int minY();

    /** Exclusive. */
    int maxY();

    boolean isSectionEmpty(int sectionBottomY);

    /** Returns a registry index. */
    int get(int localX, int y, int localZ);

    void set(int localX, int y, int localZ, int block);

    /** The water block's index if the block here holds water (waterlogged plants, slabs), otherwise -1. */
    default int waterOf(int localX, int y, int localZ) {
        return -1;
    }

    /** Lets a generated fluid block start flowing after the given number of ticks. */
    void scheduleFluidTick(int localX, int y, int localZ, int delayTicks);
}
