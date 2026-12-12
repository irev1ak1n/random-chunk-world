package dev.randomchunk.core.config;

import dev.randomchunk.core.Category;
import dev.randomchunk.core.FluidMode;
import dev.randomchunk.core.Preset;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record ModConfig(
        boolean enabled,
        Preset preset,
        String seed,
        boolean otherDimensions,
        Map<String, DimensionConfig> dimensions,
        Map<Category, Double> categoryWeights,
        Map<String, Double> materialWeights,
        List<String> whitelist,
        List<String> blacklist,
        boolean replaceNaturalFluids,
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
        int locateMaxRadius,
        boolean debugLogging,
        List<Forced> forcedChunks) {

    /** A null preset or empty override map means "use the global one". */
    public record DimensionConfig(boolean enabled, Preset preset, Map<Category, Double> categoryWeights) {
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

    public Map<Category, Double> weightsFor(DimensionConfig dimension) {
        Map<Category, Double> weights = new EnumMap<>(Category.class);
        weights.putAll((dimension.preset() != null ? dimension.preset() : preset).weights());
        // Global overrides apply to the global preset; a dimension's own preset replaces them.
        if (dimension.preset() == null) {
            weights.putAll(categoryWeights);
        }
        weights.putAll(dimension.categoryWeights());
        return weights;
    }
}
