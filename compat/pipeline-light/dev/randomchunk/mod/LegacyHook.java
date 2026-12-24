package dev.randomchunk.mod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.List;

/** Entry point for the generation step mixin, which cannot see package-private classes. */
public final class LegacyHook {
    private LegacyHook() {
    }

    public static void run(ServerLevel level, List<ChunkAccess> square, ChunkAccess chunk) {
        int centerX = PosCompat.x(chunk.getPos());
        int centerZ = PosCompat.z(chunk.getPos());
        ChunkProcessor.process(level, (x, z) -> Pipeline.neighbour(square, centerX, centerZ, x, z), chunk);
    }
}
