package dev.randomchunk.mod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;

import java.util.List;

final class Pipeline {
    // Structure starts are read up to this many chunks away, so the step waits for that whole square.
    static final int RANGE = 8;

    private Pipeline() {
    }

    static boolean isOrdered() {
        return ChunkStatus.INITIALIZE_LIGHT.getRange() >= RANGE
                && ChunkStatus.getStatusAroundFullChunk(ChunkStatus.getDistance(ChunkStatus.INITIALIZE_LIGHT) + 1)
                .isOrAfter(ChunkStatus.FEATURES);
    }

    static boolean isPastGeneration(ChunkAccess chunk) {
        return chunk.getStatus().isOrAfter(ChunkStatus.INITIALIZE_LIGHT);
    }

    static ChunkAccess structureStarts(ServerLevel level, int x, int z) {
        return level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS);
    }

    /** The generation step hands over its square of chunks row by row, nearest to the north-west first. */
    static ChunkAccess neighbour(List<ChunkAccess> square, int centerX, int centerZ, int x, int z) {
        int side = (int) Math.round(Math.sqrt(square.size()));
        int radius = side / 2;
        int dx = x - centerX;
        int dz = z - centerZ;
        if (Math.abs(dx) > radius || Math.abs(dz) > radius) {
            return null;
        }
        int guess = (dz + radius) * side + dx + radius;
        if (guess < square.size() && matches(square.get(guess), x, z)) {
            return square.get(guess);
        }
        for (ChunkAccess chunk : square) {
            if (matches(chunk, x, z)) {
                return chunk;
            }
        }
        return null;
    }

    private static boolean matches(ChunkAccess chunk, int x, int z) {
        return PosCompat.x(chunk.getPos()) == x && PosCompat.z(chunk.getPos()) == z;
    }
}
