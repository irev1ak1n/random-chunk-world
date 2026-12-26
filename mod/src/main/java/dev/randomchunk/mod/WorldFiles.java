package dev.randomchunk.mod;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The folder inside the world where the mod keeps what belongs to that world alone. */
final class WorldFiles {
    private WorldFiles() {
    }

    static Path dir(MinecraftServer server) {
        Path dir = server.getWorldPath(LevelResource.ROOT).resolve("randomchunkworld");
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            RandomChunkWorld.LOGGER.error("could not create {}: {}", dir, e.toString());
        }
        return dir;
    }
}
