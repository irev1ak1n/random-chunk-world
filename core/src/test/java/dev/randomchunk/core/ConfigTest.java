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
        assertEquals(50, config.weightsFor(config.dimension("minecraft:the_end") == null
                ? new ModConfig.DimensionConfig(true, null, java.util.Map.of())
                : config.dimension("minecraft:the_end")).get(Category.TNT));
        assertEquals(8, config.weightsFor(config.dimension("minecraft:the_nether")).get(Category.TNT));
        assertEquals(0, config.weightsFor(config.dimension("minecraft:overworld")).get(Category.LAVA));
        assertEquals(null, config.dimension("mod:other"));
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
