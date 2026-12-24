package dev.randomchunk.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

final class SpawnCompat {
    private SpawnCompat() {
    }

    static BlockPos get(MinecraftServer server) {
        return server.overworld().getSharedSpawnPos();
    }

    static void set(MinecraftServer server, BlockPos spawn) {
        server.overworld().setDefaultSpawnPos(spawn, 0.0f);
    }
}
