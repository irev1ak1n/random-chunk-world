package dev.randomchunk.core;

/** The solid obsidian cylinder of an End tower, from the bottom of the world up to the crystal platform. */
public record Pillar(int centerX, int centerZ, int radius, int topY) {
    public boolean intersectsChunk(int chunkX, int chunkZ) {
        return centerX + radius >= chunkX << 4 && centerX - radius <= (chunkX << 4) + 15
                && centerZ + radius >= chunkZ << 4 && centerZ - radius <= (chunkZ << 4) + 15;
    }

    /** True for every block of the tower, the rim and the top layer included. */
    public boolean contains(int x, int y, int z) {
        return y < topY && inDisk(x, z);
    }

    private boolean inDisk(int x, int z) {
        int dx = x - centerX;
        int dz = z - centerZ;
        return dx * dx + dz * dz <= radius * radius + 1;
    }
}
