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
    void autoFluidModeIsNaturalAndAnExplicitModeWins() {
        ModConfig auto = ConfigParser.parse("{}").config();
        ModConfig contained = ConfigParser.parse("{ \"fluids\": { \"mode\": \"contained\" } }").config();
        assertEquals(FluidMode.NATURAL, auto.fluidModeFor("minecraft:overworld"));
        assertEquals(FluidMode.CONTAINED, contained.fluidModeFor("minecraft:overworld"));
    }

    @Test
    void defaultFileIsValid() {
        ConfigParser.Result result = ConfigParser.parse(DefaultConfig.TEXT);
        assertTrue(result.ok(), result.errors().toString());
        assertTrue(result.config().enabled());
        assertTrue(result.warnings().isEmpty(), result.warnings().toString());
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
                { "materialWeights": { "minecraft:stone": -1 },
                  "fluids": { "mode": "flood" }, "spawnSafety": { "searchRadiusChunks": 0 } }""");
        assertFalse(result.ok());
        assertTrue(result.errors().size() >= 3, result.errors().toString());
    }

    @Test
    void brokenJsonIsRejectedNotThrown() {
        assertFalse(ConfigParser.parse("{ nope").ok());
        assertFalse(ConfigParser.parse("[]").ok());
    }

    @Test
    void removedKeysAreAcceptedWithAWarning() {
        ConfigParser.Result old = ConfigParser.parse("""
                { "preset": "extreme", "categoryWeights": { "tnt": 50 }, "distribution": { "regionSizeChunks": 16 },
                  "dimensions": { "minecraft:overworld": { "preset": "extreme" } } }""");
        assertTrue(old.ok(), old.errors().toString());
        assertEquals(4, old.warnings().size(), old.warnings().toString());
        assertTrue(ConfigParser.parse("{ \"preset\": \"classic\", \"categoryWeights\": {} }").warnings().isEmpty());
    }

    @Test
    void newSectionsHaveSensibleDefaultsAndValidate() {
        ModConfig config = ConfigParser.parse("{}").config();
        assertTrue(config.adjacencyEnabled() && config.adjacencyDiagonal() && config.rerollNaturalHazards());
        assertTrue(config.preserveNaturalWater() && config.preserveNaturalLava());
        assertEquals(StructureMode.FUNCTIONAL, config.structureMode());
        assertEquals(Vegetation.REPLACE, config.vegetation());
        assertEquals(2, (int) config.adjacencyRules().get("tnt-lava"));

        ModConfig custom = ConfigParser.parse("""
                { "adjacency": { "diagonal": false, "rules": { "tnt-water": 3, "tnt-lava": 0 } },
                  "naturalFluids": { "preserveLava": false },
                  "structures": { "mode": "vanilla", "overrides": { "village_plains": "full" } },
                  "categoryOverrides": { "minecraft:stone": "valuable" },
                  "terrain": { "vegetation": "keep" } }""").config();
        assertFalse(custom.adjacencyDiagonal());
        assertEquals(3, (int) custom.adjacencyRules().get("tnt-water"));
        assertEquals(0, (int) custom.adjacencyRules().get("tnt-lava"));
        assertFalse(custom.preserveNaturalLava());
        assertEquals(StructureMode.VANILLA, custom.structureMode());
        assertEquals(StructureMode.FULL, custom.structureModeFor("minecraft:village_plains"));
        assertEquals(Category.VALUABLE, custom.categoryOverrides().get("minecraft:stone"));
        assertEquals(Vegetation.KEEP, custom.vegetation());

        ConfigParser.Result bad = ConfigParser.parse("""
                { "adjacency": { "rules": { "tnt": 2, "tnt-lava": 99 } },
                  "structures": { "mode": "wild" }, "terrain": { "vegetation": "mow" },
                  "categoryOverrides": { "minecraft:stone": "nope" } }""");
        assertFalse(bad.ok());
        assertTrue(bad.errors().size() >= 5, bad.errors().toString());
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

    @Test
    void moddedBlocksAndCategorySelectors() {
        assertFalse(ConfigParser.parse("{}").config().moddedBlocks());
        assertTrue(ConfigParser.parse("{ \"moddedBlocks\": true }").config().moddedBlocks());
        assertTrue(ConfigParser.parse("{ \"blacklist\": [\"category:tnt\", \"#minecraft:logs\"] }").ok());
        assertFalse(ConfigParser.parse("{ \"whitelist\": [\"category:nothing\"] }").ok());
    }
}
