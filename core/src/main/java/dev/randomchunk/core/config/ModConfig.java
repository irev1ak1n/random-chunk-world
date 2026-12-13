package dev.randomchunk.core.config;

import dev.randomchunk.core.Adjacency;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.FluidMode;
import dev.randomchunk.core.Preset;
import dev.randomchunk.core.StructureMode;
import dev.randomchunk.core.Vegetation;
import dev.randomchunk.core.WeightRange;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record ModConfig(
        boolean enabled,
        Preset preset,
        String seed,
        boolean otherDimensions,
        Map<String, DimensionConfig> dimensions,
        Map<Category, WeightRange> categoryRanges,
        Map<String, Double> materialWeights,
        Map<String, Category> categoryOverrides,
        List<String> whitelist,
        List<String> blacklist,
        int regionSize,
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
        List<Forced> forcedChunks) {

    /** A null preset or empty override map means "use the global one". */
    public record DimensionConfig(boolean enabled, Preset preset, Map<Category, WeightRange> categoryRanges) {
    }

    public record Forced(String dimension, int chunkX, int chunkZ, String block) {
    }

    /** Settings that apply to one dimension, or null if it is not randomized. */
    public DimensionConfig dimension(String id) {
        DimensionConfig configured = dimensions.get(id);
        if (configured != null) {
            return configured.enabled() ? configured : null;
        }
        return otherDimensions ? new DimensionConfig(true, null, Map.of()) : null;
    }

    /** The mode that applies to one dimension, with "auto" resolved from its preset. */
    public FluidMode fluidModeFor(String dimensionId) {
        if (fluidMode != FluidMode.AUTO) {
            return fluidMode;
        }
        DimensionConfig configured = dimensions.get(dimensionId);
        Preset effective = configured != null && configured.preset() != null ? configured.preset() : preset;
        return effective == Preset.EXTREME ? FluidMode.CONTROLLED : FluidMode.NATURAL;
    }

    public Map<Category, WeightRange> rangesFor(DimensionConfig dimension) {
        Map<Category, WeightRange> ranges = new EnumMap<>(Category.class);
        ranges.putAll((dimension.preset() != null ? dimension.preset() : preset).ranges());
        // Global overrides apply to the global preset; a dimension's own preset replaces them.
        if (dimension.preset() == null) {
            ranges.putAll(categoryRanges);
        }
        ranges.putAll(dimension.categoryRanges());
        return ranges;
    }

    public StructureMode structureModeFor(String structureId) {
        return structureOverrides.getOrDefault(structureId, structureMode);
    }

    public Adjacency adjacency() {
        return Adjacency.of(adjacencyEnabled, adjacencyDiagonal, adjacencyRules);
    }
}
