package dev.randomchunk.core.config;

import dev.randomchunk.core.Adjacency;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.FluidMode;
import dev.randomchunk.core.StructureMode;
import dev.randomchunk.core.Vegetation;

import java.util.List;
import java.util.Map;

public record ModConfig(
        boolean enabled,
        String seed,
        boolean otherDimensions,
        Map<String, DimensionConfig> dimensions,
        Map<String, Double> materialWeights,
        Map<String, Category> categoryOverrides,
        List<String> whitelist,
        List<String> blacklist,
        boolean adjacencyEnabled,
        boolean adjacencyDiagonal,
        Map<String, Integer> adjacencyRules,
        boolean rerollNaturalHazards,
        boolean preserveNaturalWater,
        boolean preserveNaturalLava,
        boolean voidRemovesBedrock,
        FluidMode fluidMode,
        int fluidBudget,
        boolean waterInNether,
        int tntMaxPrimed,
        boolean spawnSafety,
        int spawnSearchRadius,
        boolean progression,
        boolean endTowers,
        boolean endCentre,
        boolean keepContainers,
        StructureMode structureMode,
        Map<String, StructureMode> structureOverrides,
        boolean keepFunctionalBlocks,
        Vegetation vegetation,
        int locateMaxRadius,
        boolean debugLogging,
        List<Forced> forcedChunks,
        boolean moddedBlocks,
        boolean whitelistEnabled) {

    /** The same configuration with other filter lists. */
    public ModConfig withLists(List<String> newWhitelist, List<String> newBlacklist) {
        return new ModConfig(enabled, seed, otherDimensions, dimensions, materialWeights, categoryOverrides,
                newWhitelist, newBlacklist, adjacencyEnabled, adjacencyDiagonal, adjacencyRules, rerollNaturalHazards,
                preserveNaturalWater, preserveNaturalLava, voidRemovesBedrock, fluidMode, fluidBudget, waterInNether,
                tntMaxPrimed, spawnSafety, spawnSearchRadius, progression, endTowers, endCentre, keepContainers,
                structureMode, structureOverrides, keepFunctionalBlocks, vegetation, locateMaxRadius, debugLogging,
                forcedChunks, moddedBlocks, whitelistEnabled);
    }

    public record DimensionConfig(boolean enabled) {
    }

    public record Forced(String dimension, int chunkX, int chunkZ, String block) {
    }

    /** Settings that apply to one dimension, or null if it is not randomized. */
    public DimensionConfig dimension(String id) {
        DimensionConfig configured = dimensions.get(id);
        if (configured != null) {
            return configured.enabled() ? configured : null;
        }
        return otherDimensions ? new DimensionConfig(true) : null;
    }

    /** The mode that applies to one dimension, with "auto" resolved: natural unless a mode is chosen. */
    public FluidMode fluidModeFor(String dimensionId) {
        return fluidMode == FluidMode.AUTO ? FluidMode.NATURAL : fluidMode;
    }

    public StructureMode structureModeFor(String structureId) {
        return structureOverrides.getOrDefault(structureId, structureMode);
    }

    public Adjacency adjacency() {
        return Adjacency.of(adjacencyEnabled, adjacencyDiagonal, adjacencyRules);
    }
}
