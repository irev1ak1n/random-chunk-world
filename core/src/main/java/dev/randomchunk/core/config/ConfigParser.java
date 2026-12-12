package dev.randomchunk.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.FluidMode;
import dev.randomchunk.core.Preset;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads the configuration and reports every problem instead of stopping at the first. */
public final class ConfigParser {
    private ConfigParser() {
    }

    public record Result(ModConfig config, List<String> errors, List<String> warnings) {
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    public static Result parse(String text) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        JsonObject root;
        try {
            JsonElement element = JsonParser.parseString(text);
            if (!element.isJsonObject()) {
                return new Result(null, List.of("the file must contain a JSON object"), warnings);
            }
            root = element.getAsJsonObject();
        } catch (JsonParseException e) {
            return new Result(null, List.of("not valid JSON: " + e.getMessage()), warnings);
        }
        Reader in = new Reader(errors, warnings);

        boolean enabled = in.bool(root, "enabled", true);
        Preset preset = in.preset(root, "preset", Preset.CLASSIC);
        String seed = in.string(root, "seed", "");
        boolean other = in.bool(root, "otherDimensions", false);

        Map<String, ModConfig.DimensionConfig> dimensions = new LinkedHashMap<>();
        JsonObject dims = in.object(root, "dimensions");
        if (!root.has("dimensions")) {
            for (String vanilla : new String[]{"minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"}) {
                dimensions.put(vanilla, new ModConfig.DimensionConfig(true, null, Map.of()));
            }
        }
        for (Map.Entry<String, JsonElement> entry : dims.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                errors.add("dimensions." + entry.getKey() + " must be an object");
                continue;
            }
            JsonObject d = entry.getValue().getAsJsonObject();
            String path = "dimensions." + entry.getKey();
            Preset own = d.has("preset") ? in.preset(d, "preset", null) : null;
            dimensions.put(entry.getKey(), new ModConfig.DimensionConfig(in.bool(d, "enabled", true), own,
                    in.categoryWeights(d, "categoryWeights", path + ".categoryWeights")));
        }

        Map<Category, Double> weights = in.categoryWeights(root, "categoryWeights", "categoryWeights");
        Map<String, Double> materials = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : in.object(root, "materialWeights").entrySet()) {
            Double value = in.number(entry.getValue(), "materialWeights." + entry.getKey());
            if (value != null) {
                materials.put(entry.getKey(), value);
            }
        }

        JsonObject fluids = in.object(root, "fluids");
        FluidMode mode = FluidMode.NATURAL;
        if (fluids.has("mode")) {
            String raw = in.string(fluids, "mode", "natural");
            mode = FluidMode.byKey(raw).orElse(null);
            if (mode == null) {
                errors.add("fluids.mode must be natural, controlled or contained, not \"" + raw + "\"");
                mode = FluidMode.NATURAL;
            }
        }
        int fluidBudget = in.integer(fluids, "updateBudgetPerChunk", 1024, 0, 1_000_000, "fluids");
        JsonObject voids = in.object(root, "voidChunks");
        JsonObject tnt = in.object(root, "tnt");
        JsonObject spawn = in.object(root, "spawnSafety");
        JsonObject protect = in.object(root, "protection");
        JsonObject commands = in.object(root, "commands");
        JsonObject debug = in.object(root, "debug");

        List<ModConfig.Forced> forced = new ArrayList<>();
        for (String line : in.strings(debug, "forcedChunks")) {
            String[] parts = line.trim().split("\\s+");
            try {
                if (parts.length != 4) {
                    throw new NumberFormatException();
                }
                forced.add(new ModConfig.Forced(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                        parts[3]));
            } catch (NumberFormatException e) {
                errors.add("debug.forcedChunks: \"" + line + "\" must look like \"minecraft:overworld 0 0 minecraft:tnt\"");
            }
        }

        ModConfig config = new ModConfig(enabled, preset, seed, other, dimensions, weights, materials,
                in.strings(root, "whitelist"), in.strings(root, "blacklist"),
                in.bool(root, "replaceNaturalFluids", true),
                in.bool(voids, "removeBedrock", true),
                mode, fluidBudget, in.bool(fluids, "waterInNether", true),
                in.integer(tnt, "maxPrimedPerDimension", 2000, 0, 1_000_000, "tnt"),
                in.bool(spawn, "enabled", true),
                in.integer(spawn, "searchRadiusChunks", 48, 1, 512, "spawnSafety"),
                in.bool(protect, "progression", true),
                in.bool(protect, "endTowers", true),
                in.bool(protect, "endCentralChunks", true),
                in.bool(protect, "keepLootContainers", true),
                in.integer(commands, "locateMaxRadiusChunks", 128, 1, 1024, "commands"),
                in.bool(debug, "logging", false),
                forced);
        return new Result(errors.isEmpty() ? config : null, errors, warnings);
    }

    private record Reader(List<String> errors, List<String> warnings) {
        boolean bool(JsonObject o, String key, boolean fallback) {
            if (!o.has(key)) {
                return fallback;
            }
            JsonElement e = o.get(key);
            if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
                return e.getAsBoolean();
            }
            errors.add(key + " must be true or false");
            return fallback;
        }

        String string(JsonObject o, String key, String fallback) {
            if (!o.has(key)) {
                return fallback;
            }
            JsonElement e = o.get(key);
            if (e.isJsonPrimitive()) {
                return e.getAsString();
            }
            errors.add(key + " must be text");
            return fallback;
        }

        JsonObject object(JsonObject o, String key) {
            if (!o.has(key)) {
                return new JsonObject();
            }
            if (o.get(key).isJsonObject()) {
                return o.getAsJsonObject(key);
            }
            errors.add(key + " must be an object");
            return new JsonObject();
        }

        List<String> strings(JsonObject o, String key) {
            List<String> list = new ArrayList<>();
            if (!o.has(key)) {
                return list;
            }
            if (!o.get(key).isJsonArray()) {
                errors.add(key + " must be a list of text");
                return list;
            }
            for (JsonElement e : o.getAsJsonArray(key)) {
                if (e.isJsonPrimitive()) {
                    list.add(e.getAsString());
                } else {
                    errors.add(key + " must only contain text");
                }
            }
            return list;
        }

        int integer(JsonObject o, String key, int fallback, int min, int max, String section) {
            if (!o.has(key)) {
                return fallback;
            }
            try {
                int value = o.get(key).getAsInt();
                if (value < min || value > max) {
                    errors.add(section + "." + key + " must be between " + min + " and " + max);
                    return fallback;
                }
                return value;
            } catch (RuntimeException e) {
                errors.add(section + "." + key + " must be a whole number");
                return fallback;
            }
        }

        Double number(JsonElement e, String path) {
            try {
                double value = e.getAsDouble();
                if (Double.isNaN(value) || Double.isInfinite(value) || value < 0) {
                    errors.add(path + " must be a finite number that is not negative");
                    return null;
                }
                return value;
            } catch (RuntimeException ex) {
                errors.add(path + " must be a number");
                return null;
            }
        }

        Preset preset(JsonObject o, String key, Preset fallback) {
            if (!o.has(key)) {
                return fallback;
            }
            String raw = o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
            return Preset.byKey(raw).orElseGet(() -> {
                errors.add(key + " must be classic, balanced, extreme or custom, not \"" + raw + "\"");
                return fallback;
            });
        }

        Map<Category, Double> categoryWeights(JsonObject o, String key, String path) {
            Map<Category, Double> weights = new EnumMap<>(Category.class);
            for (Map.Entry<String, JsonElement> entry : object(o, key).entrySet()) {
                Category category = Category.byKey(entry.getKey()).orElse(null);
                if (category == null) {
                    errors.add(path + "." + entry.getKey() + " is not a category");
                    continue;
                }
                Double value = number(entry.getValue(), path + "." + entry.getKey());
                if (value != null) {
                    weights.put(category, value);
                }
            }
            return weights;
        }
    }
}
