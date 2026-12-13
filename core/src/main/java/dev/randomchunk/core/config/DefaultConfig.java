package dev.randomchunk.core.config;

/** Written on first start. Every key is optional; see CONFIGURATION.md. */
public final class DefaultConfig {
    public static final String TEXT = """
            {
              "enabled": true,
              "preset": "classic",
              "seed": "",
              "dimensions": {
                "minecraft:overworld": { "enabled": true },
                "minecraft:the_nether": { "enabled": true },
                "minecraft:the_end": { "enabled": true }
              },
              "otherDimensions": false,
              "categoryWeights": {},
              "materialWeights": {},
              "categoryOverrides": {},
              "whitelist": [],
              "blacklist": [],
              "distribution": { "regionSizeChunks": 32 },
              "adjacency": { "enabled": true, "diagonal": true, "rerollNaturalHazards": true, "rules": {} },
              "naturalFluids": { "preserveWater": true, "preserveLava": true },
              "structures": { "mode": "functional", "keepFunctionalBlocks": true, "overrides": {} },
              "terrain": { "vegetation": "replace" },
              "voidChunks": { "removeBedrock": true },
              "fluids": { "mode": "auto", "updateBudgetPerChunk": 1024, "waterInNether": true },
              "tnt": { "maxPrimedPerDimension": 2000 },
              "spawnSafety": { "enabled": true, "searchRadiusChunks": 48 },
              "protection": {
                "progression": true,
                "endTowers": true,
                "endCentralChunks": true,
                "keepLootContainers": true
              },
              "commands": { "locateMaxRadiusChunks": 128 },
              "debug": { "logging": false, "forcedChunks": [] }
            }
            """;

    private DefaultConfig() {
    }
}
