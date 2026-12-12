package dev.randomchunk.mod;

import dev.randomchunk.core.ChunkPlan;
import dev.randomchunk.core.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Moves the spawn of a brand new world onto solid, harmless terrain. Existing worlds are never touched. */
final class SpawnSafety {
    private SpawnSafety() {
    }

    static void apply(MinecraftServer server, ServerRuntime runtime) {
        ServerRuntime.Generation generation = runtime.generation();
        if (!generation.loaded().active() || !generation.config().spawnSafety()) {
            return;
        }
        ServerLevel overworld = server.overworld();
        Path marker = server.getWorldPath(LevelResource.ROOT).resolve("randomchunkworld-spawn.txt");
        // A world that has already been played keeps the spawn the player knows.
        if (Files.exists(marker) || overworld.getGameTime() > 0) {
            RandomChunkWorld.LOGGER.info("spawn safety: existing world, spawn left alone (marker {}, game time {})",
                    Files.exists(marker), overworld.getGameTime());
            return;
        }
        Optional<ServerRuntime.Plan> plan = generation.plan(overworld);
        if (plan.isEmpty() || plan.get().chunks() == null) {
            return;
        }
        ChunkPlan chunks = plan.get().chunks();
        BlockPos current = server.getRespawnData().pos();
        int originX = current.getX() >> 4;
        int originZ = current.getZ() >> 4;
        int radius = generation.config().spawnSearchRadius();

        // Prefer a chunk whose neighbours are safe too, since spawning scatters players a little.
        for (int level : new int[]{1, 0}) {
            for (int r = 0; r <= radius; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                            continue;
                        }
                        if (isSafe(chunks, originX + dx, originZ + dz, level)) {
                            move(server, overworld, marker, originX + dx, originZ + dz, current);
                            return;
                        }
                    }
                }
            }
        }
        RandomChunkWorld.LOGGER.warn("spawn safety: no safe chunk within {} chunks; spawn left where it was", radius);
        write(marker);
    }

    // Level 1 checks the four sides, 0 only the chunk itself.
    private static boolean isSafe(ChunkPlan chunks, int chunkX, int chunkZ, int level) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean corner = x != 0 && z != 0;
                boolean centre = x == 0 && z == 0;
                if (level == 0 && !centre || level == 1 && corner) {
                    continue;
                }
                if (!chunks.assign(chunkX + x, chunkZ + z).category().isPlainSolid()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void move(MinecraftServer server, ServerLevel level, Path marker, int chunkX, int chunkZ,
                             BlockPos old) {
        int x = (chunkX << 4) + 8;
        int z = (chunkZ << 4) + 8;
        level.getChunk(chunkX, chunkZ);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos spawn = new BlockPos(x, y, z);
        server.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, spawn, 0.0f, 0.0f));
        RandomChunkWorld.LOGGER.info("spawn safety: moved the world spawn from {} to {}", old.toShortString(),
                spawn.toShortString());
        write(marker);
    }

    private static void write(Path marker) {
        try {
            Files.writeString(marker, "spawn checked\n");
        } catch (IOException e) {
            RandomChunkWorld.LOGGER.warn("could not write {}: {}", marker, e.toString());
        }
    }
}
