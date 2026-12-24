package dev.randomchunk.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;

final class SpawnCompat {
    private SpawnCompat() {
    }

    static BlockPos get(MinecraftServer server) {
        return server.getRespawnData().pos();
    }

    static void set(MinecraftServer server, BlockPos spawn) {
        server.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, spawn, 0.0f, 0.0f));
    }
}
