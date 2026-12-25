package dev.randomchunk.mod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.randomchunk.core.ChunkPlan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * Chunks a player fixed by hand. Kept next to the configuration, keyed by world seed and dimension, so a world
 * keeps its choices across restarts. Only chunks that are not generated yet are affected.
 */
final class ChunkOverrides {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;

    ChunkOverrides(Path configDir) {
        this.file = configDir.resolve("randomchunkworld-chunks.json");
    }

    /** Material ids by chunk key for one world and dimension. */
    synchronized Map<Long, String> read(long worldSeed, String dimension) {
        Map<Long, String> found = new HashMap<>();
        if (!Files.exists(file)) {
            return found;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("chunks")) {
                JsonObject o = e.getAsJsonObject();
                if (o.get("seed").getAsLong() == worldSeed && o.get("dimension").getAsString().equals(dimension)) {
                    found.put(ChunkPlan.key(o.get("x").getAsInt(), o.get("z").getAsInt()), o.get("block").getAsString());
                }
            }
        } catch (IOException | RuntimeException e) {
            RandomChunkWorld.LOGGER.error("{} could not be read, hand-made chunk choices are ignored: {}", file, e.toString());
        }
        return found;
    }

    /** Sets the material of a chunk, or removes the choice if {@code block} is null. */
    synchronized void write(long worldSeed, String dimension, int x, int z, String block) throws IOException {
        JsonArray kept = new JsonArray();
        if (Files.exists(file)) {
            try {
                for (JsonElement e : JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                        .getAsJsonObject().getAsJsonArray("chunks")) {
                    JsonObject o = e.getAsJsonObject();
                    boolean same = o.get("seed").getAsLong() == worldSeed && o.get("dimension").getAsString().equals(dimension)
                            && o.get("x").getAsInt() == x && o.get("z").getAsInt() == z;
                    if (!same) {
                        kept.add(o);
                    }
                }
            } catch (RuntimeException e) {
                throw new IOException(file + " is not valid; fix or delete it first", e);
            }
        }
        if (block != null) {
            JsonObject o = new JsonObject();
            o.addProperty("seed", worldSeed);
            o.addProperty("dimension", dimension);
            o.addProperty("x", x);
            o.addProperty("z", z);
            o.addProperty("block", block);
            kept.add(o);
        }
        JsonObject root = new JsonObject();
        root.add("chunks", kept);
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(root), StandardCharsets.UTF_8);
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
