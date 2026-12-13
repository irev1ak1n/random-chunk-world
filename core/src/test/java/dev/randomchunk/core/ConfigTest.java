package dev.randomchunk.core;

import dev.randomchunk.core.config.ConfigParser;
import dev.randomchunk.core.config.DefaultConfig;
import dev.randomchunk.core.config.ModConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigTest {
    @Test
    void autoFluidModeIsControlledOnlyForExtreme() {
        ModConfig classic = ConfigParser.parse("{}").config();
        ModConfig extreme = ConfigParser.parse("{ \"preset\": \"extreme\" }").config();
        ModConfig natural = ConfigParser.parse("{ \"preset\": \"extreme\", \"fluids\": { \"mode\": \"natural\" } }").config();
        assertEquals(FluidMode.NATURAL, classic.fluidModeFor("minecraft:overworld"));
        assertEquals(FluidMode.CONTROLLED, extreme.fluidModeFor("minecraft:overworld"));
        assertEquals(FluidMode.NATURAL, natural.fluidModeFor("minecraft:overworld"));
    }

    @Test
    void defaultFileIsValid() {
        ConfigParser.Result result = ConfigParser.parse(DefaultConfig.TEXT);
        assertTrue(result.ok(), result.errors().toString());
        assertTrue(result.config().enabled());
        assertEquals(Preset.CLASSIC, result.config().preset());
    }

    @Test
    void missingDimensionsMeansTheVanillaOnes() {
        ModConfig config = ConfigParser.parse("{}").config();
        assertTrue(config.dimension("minecraft:the_nether") != null);
        assertTrue(config.dimension("minecraft:the_end") != null);
        assertEquals(null, config.dimension("other:dim"));
    }

    @Test
    void invalidValuesAreReportedTogether() {
        ConfigParser.Result result = ConfigParser.parse("""
                { "preset": "wild", "categoryWeights": { "lava": -1, "nothing": 2 },
                  "fluids": { "mode": "flood" }, "spawnSafety": { "searchRadiusChunks": 0 } }""");
        assertFalse(result.ok());
        assertTrue(result.errors().size() >= 4, result.errors().toString());
    }

    @Test
    void brokenJsonIsRejectedNotThrown() {
        assertFalse(ConfigParser.parse("{ nope").ok());
        assertFalse(ConfigParser.parse("[]").ok());
    }

    @Test
    void weightsLayerPresetGlobalAndDimension() {
        ModConfig config = ConfigParser.parse("""
                { "preset": "balanced", "categoryWeights": { "tnt": 50 },
                  "dimensions": { "minecraft:the_nether": { "preset": "extreme" },
                                  "minecraft:overworld": { "categoryWeights": { "lava": 0 } } } }""").config();
        // The End is not listed, so it falls back to the global layer.
        assertEquals(WeightRange.fixed(50), config.rangesFor(new ModConfig.DimensionConfig(true, null,
                java.util.Map.of())).get(Category.TNT));
        assertEquals(Preset.EXTREME.ranges().get(Category.TNT),
                config.rangesFor(config.dimension("minecraft:the_nether")).get(Category.TNT));
        assertEquals(WeightRange.ZERO, config.rangesFor(config.dimension("minecraft:overworld")).get(Category.LAVA));
        assertEquals(null, config.dimension("mod:other"));
    }

    @Test
    void weightRangesAcceptNumbersAndMinMaxObjects() {
        ModConfig config = ConfigParser.parse("""
                { "categoryWeights": { "tnt": 7, "water": { "min": 2, "max": 9 }, "gravity": { "min": 0, "max": 0 } } }""")
                .config();
        assertEquals(WeightRange.fixed(7), config.categoryRanges().get(Category.TNT));
        assertEquals(new WeightRange(2, 9), config.categoryRanges().get(Category.WATER));
        assertEquals(WeightRange.ZERO, config.categoryRanges().get(Category.GRAVITY));
        assertFalse(ConfigParser.parse("{ \"categoryWeights\": { \"tnt\": { \"min\": 9, \"max\": 2 } } }").ok());
        assertFalse(ConfigParser.parse("{ \"categoryWeights\": { \"tnt\": { \"min\": 1 } } }").ok());
        assertFalse(ConfigParser.parse("{ \"categoryWeights\": { \"tnt\": -3 } }").ok());
    }

    @Test
    void newSectionsHaveSensibleDefaultsAndValidate() {
        ModConfig config = ConfigParser.parse("{}").config();
        assertEquals(32, config.regionSize());
        assertTrue(config.adjacencyEnabled() && config.adjacencyDiagonal() && config.rerollNaturalHazards());
        assertTrue(config.preserveNaturalWater() && config.preserveNaturalLava());
        assertEquals(StructureMode.FUNCTIONAL, config.structureMode());
        assertEquals(Vegetation.REPLACE, config.vegetation());
        assertEquals(2, (int) config.adjacencyRules().get("tnt-lava"));

        ModConfig custom = ConfigParser.parse("""
                { "distribution": { "regionSizeChunks": 16 },
                  "adjacency": { "diagonal": false, "rules": { "tnt-water": 3, "tnt-lava": 0 } },
                  "naturalFluids": { "preserveLava": false },
                  "structures": { "mode": "vanilla", "overrides": { "village_plains": "full" } },
                  "categoryOverrides": { "minecraft:stone": "valuable" },
                  "terrain": { "vegetation": "keep" } }""").config();
        assertEquals(16, custom.regionSize());
        assertFalse(custom.adjacencyDiagonal());
        assertEquals(3, (int) custom.adjacencyRules().get("tnt-water"));
        assertEquals(0, (int) custom.adjacencyRules().get("tnt-lava"));
        assertFalse(custom.preserveNaturalLava());
        assertEquals(StructureMode.VANILLA, custom.structureMode());
        assertEquals(StructureMode.FULL, custom.structureModeFor("minecraft:village_plains"));
        assertEquals(Category.VALUABLE, custom.categoryOverrides().get("minecraft:stone"));
        assertEquals(Vegetation.KEEP, custom.vegetation());

        ConfigParser.Result bad = ConfigParser.parse("""
                { "distribution": { "regionSizeChunks": 0 }, "adjacency": { "rules": { "tnt": 2, "tnt-lava": 99 } },
                  "structures": { "mode": "wild" }, "terrain": { "vegetation": "mow" },
                  "categoryOverrides": { "minecraft:stone": "nope" } }""");
        assertFalse(bad.ok());
        assertTrue(bad.errors().size() >= 6, bad.errors().toString());
    }

    @Test
    void oldReplaceNaturalFluidsSwitchStillWorks() {
        ConfigParser.Result old = ConfigParser.parse("{ \"replaceNaturalFluids\": true }");
        assertTrue(old.ok());
        assertFalse(old.config().preserveNaturalWater());
        assertFalse(old.warnings().isEmpty());
    }

    @Test
    void forcedChunksParse() {
        ModConfig config = ConfigParser.parse("""
                { "debug": { "forcedChunks": ["minecraft:the_nether -3 4 minecraft:water"] } }""").config();
        assertEquals(new ModConfig.Forced("minecraft:the_nether", -3, 4, "minecraft:water"),
                config.forcedChunks().get(0));
        assertFalse(ConfigParser.parse("{ \"debug\": { \"forcedChunks\": [\"bad\"] } }").ok());
    }
}
