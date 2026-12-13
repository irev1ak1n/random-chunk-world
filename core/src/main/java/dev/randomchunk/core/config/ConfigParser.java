package dev.randomchunk.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.randomchunk.core.Adjacency;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.FluidMode;
import dev.randomchunk.core.Preset;
import dev.randomchunk.core.StructureMode;
import dev.randomchunk.core.Vegetation;
import dev.randomchunk.core.WeightRange;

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
                    in.categoryRanges(d, "categoryWeights", path + ".categoryWeights")));
        }

        Map<Category, WeightRange> ranges = in.categoryRanges(root, "categoryWeights", "categoryWeights");
        Map<String, Double> materials = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : in.object(root, "materialWeights").entrySet()) {
            Double value = in.number(entry.getValue(), "materialWeights." + entry.getKey());
            if (value != null) {
                materials.put(entry.getKey(), value);
            }
        }

        Map<String, Category> overrides = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : in.object(root, "categoryOverrides").entrySet()) {
            String value = entry.getValue().isJsonPrimitive() ? entry.getValue().getAsString() : "";
            Category category = Category.byKey(value).orElse(null);
            if (category == null) {
                errors.add("categoryOverrides." + entry.getKey() + " must name a category, not \"" + value + "\"");
            } else {
                overrides.put(entry.getKey(), category);
            }
        }

        JsonObject distribution = in.object(root, "distribution");
        int regionSize = in.integer(distribution, "regionSizeChunks", 32, 1, 4096, "distribution");

        JsonObject adjacency = in.object(root, "adjacency");
        Map<String, Integer> rules = new LinkedHashMap<>(Adjacency.defaultRules());
        for (Map.Entry<String, JsonElement> entry : in.object(adjacency, "rules").entrySet()) {
            if (Adjacency.parse(entry.getKey()) == null) {
                errors.add("adjacency.rules." + entry.getKey() + " must be two category names joined by a dash");
                continue;
            }
            try {
                int distance = entry.getValue().getAsInt();
                if (distance < 0 || distance > 8) {
                    errors.add("adjacency.rules." + entry.getKey() + " must be between 0 and 8");
                } else {
                    rules.put(entry.getKey(), distance);
                }
            } catch (RuntimeException e) {
                errors.add("adjacency.rules." + entry.getKey() + " must be a whole number");
            }
        }

        JsonObject natural = in.object(root, "naturalFluids");
        // The old switch replaced every generated fluid; it maps onto the two new ones.
        boolean legacyReplace = in.bool(root, "replaceNaturalFluids", false);
        if (root.has("replaceNaturalFluids")) {
            warnings.add("replaceNaturalFluids is deprecated; use naturalFluids.preserveWater and preserveLava");
        }
        JsonObject structures = in.object(root, "structures");
        StructureMode structureMode = StructureMode.FUNCTIONAL;
        if (structures.has("mode")) {
            String raw = in.string(structures, "mode", "functional");
            structureMode = StructureMode.byKey(raw).orElse(null);
            if (structureMode == null) {
                errors.add("structures.mode must be functional, vanilla or full, not \"" + raw + "\"");
                structureMode = StructureMode.FUNCTIONAL;
            }
        }
        Map<String, StructureMode> structureOverrides = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : in.object(structures, "overrides").entrySet()) {
            String raw = entry.getValue().isJsonPrimitive() ? entry.getValue().getAsString() : "";
            StructureMode mode = StructureMode.byKey(raw).orElse(null);
            if (mode == null) {
                errors.add("structures.overrides." + entry.getKey() + " must be functional, vanilla or full");
            } else {
                structureOverrides.put(entry.getKey().contains(":") ? entry.getKey() : "minecraft:" + entry.getKey(),
                        mode);
            }
        }
        JsonObject terrain = in.object(root, "terrain");
        Vegetation vegetation = Vegetation.REPLACE;
        if (terrain.has("vegetation")) {
            String raw = in.string(terrain, "vegetation", "replace");
            vegetation = Vegetation.byKey(raw).orElse(null);
            if (vegetation == null) {
                errors.add("terrain.vegetation must be replace, keep or remove, not \"" + raw + "\"");
                vegetation = Vegetation.REPLACE;
            }
        }

        JsonObject fluids = in.object(root, "fluids");
        FluidMode mode = FluidMode.AUTO;
        if (fluids.has("mode")) {
            String raw = in.string(fluids, "mode", "auto");
            mode = FluidMode.byKey(raw).orElse(null);
            if (mode == null) {
                errors.add("fluids.mode must be auto, natural, controlled or contained, not \"" + raw + "\"");
                mode = FluidMode.AUTO;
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

        ModConfig config = new ModConfig(enabled, preset, seed, other, dimensions, ranges, materials, overrides,
                in.strings(root, "whitelist"), in.strings(root, "blacklist"),
                regionSize,
                in.bool(adjacency, "enabled", true),
                in.bool(adjacency, "diagonal", true),
                rules,
                in.bool(adjacency, "rerollNaturalHazards", true),
                in.bool(natural, "preserveWater", !legacyReplace),
                in.bool(natural, "preserveLava", !legacyReplace),
                in.bool(voids, "removeBedrock", true),
                mode, fluidBudget, in.bool(fluids, "waterInNether", true),
                in.integer(tnt, "maxPrimedPerDimension", 2000, 0, 1_000_000, "tnt"),
                in.bool(spawn, "enabled", true),
                in.integer(spawn, "searchRadiusChunks", 48, 1, 512, "spawnSafety"),
                in.bool(protect, "progression", true),
                in.bool(protect, "endTowers", true),
                in.bool(protect, "endCentralChunks", true),
                in.bool(protect, "keepLootContainers", true),
                structureMode, structureOverrides,
                in.bool(structures, "keepFunctionalBlocks", true),
                vegetation,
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
            if (e == null) {
                errors.add(path + " is missing");
                return null;
            }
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

        // A plain number is a fixed weight; an object gives the range a region draws from.
        Map<Category, WeightRange> categoryRanges(JsonObject o, String key, String path) {
            Map<Category, WeightRange> ranges = new EnumMap<>(Category.class);
            for (Map.Entry<String, JsonElement> entry : object(o, key).entrySet()) {
                Category category = Category.byKey(entry.getKey()).orElse(null);
                String where = path + "." + entry.getKey();
                if (category == null) {
                    errors.add(where + " is not a category");
                    continue;
                }
                JsonElement value = entry.getValue();
                if (value.isJsonObject()) {
                    Double min = number(value.getAsJsonObject().get("min"), where + ".min");
                    Double max = number(value.getAsJsonObject().get("max"), where + ".max");
                    if (min != null && max != null) {
                        if (min > max) {
                            errors.add(where + ": min must not be larger than max");
                        } else {
                            ranges.put(category, new WeightRange(min, max));
                        }
                    }
                } else {
                    Double fixed = number(value, where);
                    if (fixed != null) {
                        ranges.put(category, WeightRange.fixed(fixed));
                    }
                }
            }
            return ranges;
        }
    }
}
