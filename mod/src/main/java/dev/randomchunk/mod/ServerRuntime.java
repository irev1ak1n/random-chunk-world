package dev.randomchunk.mod;

import dev.randomchunk.core.BlockGroups;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.ChunkPlan;
import dev.randomchunk.core.Material;
import dev.randomchunk.core.Stats;
import dev.randomchunk.core.config.ConfigStore;
import dev.randomchunk.core.config.ModConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Rules are swapped atomically, so a chunk worker never sees a mix of old and new. */
public final class ServerRuntime {
    private static final String NETHER = "minecraft:the_nether";
    private static final String END = "minecraft:the_end";

    private final Stats stats = new Stats();
    private final FeatureFlagSet features;
    private volatile Generation generation;

    ServerRuntime(ConfigStore.Loaded loaded, FeatureFlagSet features) {
        this.features = features;
        this.generation = new Generation(loaded, BlockCatalog.snapshot(features));
    }

    /** {@code chunks} is null if compiling failed, and {@code problem} says why. */
    public record Plan(ChunkPlan chunks, String problem) {
    }

    public static final class Generation {
        private final ConfigStore.Loaded loaded;
        private final BlockCatalog catalog;
        private final ConcurrentHashMap<String, Optional<Plan>> plans = new ConcurrentHashMap<>();

        private Generation(ConfigStore.Loaded loaded, BlockCatalog catalog) {
            this.loaded = loaded;
            this.catalog = catalog;
        }

        public ConfigStore.Loaded loaded() {
            return loaded;
        }

        public ModConfig config() {
            return loaded.config();
        }

        public BlockCatalog catalog() {
            return catalog;
        }

        /** Empty if the dimension is not randomized. */
        public Optional<Plan> plan(ServerLevel level) {
            if (!loaded.active()) {
                return Optional.empty();
            }
            String dimension = Compat.dimensionId(level);
            return plans.computeIfAbsent(dimension, id -> compile(id, level.getSeed()));
        }

        private Optional<Plan> compile(String dimension, long worldSeed) {
            ModConfig config = loaded.config();
            ModConfig.DimensionConfig settings = config.dimension(dimension);
            if (settings == null) {
                return Optional.empty();
            }
            List<Material> pool = new ArrayList<>();
            for (Material material : catalog.candidates()) {
                if (allowed(config, material, dimension)) {
                    Category moved = config.categoryOverrides().get(material.id());
                    pool.add(moved == null ? material : new Material(material.id(), moved, material.index()));
                }
            }
            Map<Long, Material> forced = new HashMap<>();
            RandomChunkWorld.overrides().read(worldSeed, dimension).forEach((key, block) -> {
                Material material = catalog.forceable().stream().filter(m -> m.id().equals(block)).findFirst().orElse(null);
                if (material != null) {
                    forced.put(key, material);
                }
            });
            for (ModConfig.Forced entry : config.forcedChunks()) {
                if (!entry.dimension().equals(dimension)) {
                    continue;
                }
                Material material = catalog.forceable().stream()
                        .filter(m -> m.id().equals(entry.block())).findFirst().orElse(null);
                if (material == null) {
                    RandomChunkWorld.LOGGER.warn("debug.forcedChunks: {} cannot fill a chunk", entry.block());
                } else {
                    forced.put(ChunkPlan.key(entry.chunkX(), entry.chunkZ()), material);
                }
            }
            Set<Long> safe = new HashSet<>();
            if (config.endCentre() && dimension.equals(END)) {
                for (int x = -1; x <= 0; x++) {
                    for (int z = -1; z <= 0; z++) {
                        safe.add(ChunkPlan.key(x, z));
                    }
                }
            }
            try {
                long seed = ChunkPlan.dimensionSeed(worldSeed, config.seed(), dimension);
                return Optional.of(new Plan(ChunkPlan.compile(seed, pool, config.materialWeights(),
                        forced, safe, config.adjacency()), null));
            } catch (ChunkPlan.EmptyPoolException e) {
                RandomChunkWorld.LOGGER.error("{}: {}; this dimension will not be randomized", dimension,
                        e.getMessage());
                return Optional.of(new Plan(null, e.getMessage()));
            }
        }

        private boolean allowed(ModConfig config, Material material, String dimension) {
            return eligible(config, catalog, material, dimension);
        }
    }

    /** Whether the configuration lets a material fill chunks in a dimension; the pool is every such material. */
    static boolean eligible(ModConfig config, BlockCatalog catalog, Material material, String dimension) {
        if (material.category() == Category.WATER && dimension.equals(NETHER) && !config.waterInNether()) {
            return false;
        }
        if (!config.moddedBlocks() && !material.id().startsWith("minecraft:")) {
            return false;
        }
        for (String selector : config.blacklist()) {
            if (matches(config, catalog, material, selector)) {
                return false;
            }
        }
        boolean special = !config.whitelistEnabled() || material.category() == Category.WATER
                || material.category() == Category.LAVA || material.category() == Category.VOID
                || material.category() == Category.TNT;
        if (special || config.whitelist().isEmpty()) {
            return true;
        }
        for (String selector : config.whitelist()) {
            if (matches(config, catalog, material, selector)) {
                return true;
            }
        }
        return false;
    }

    static boolean matches(ModConfig config, BlockCatalog catalog, Material material, String selector) {
        if (selector.startsWith("category:") || selector.startsWith("group:")) {
            Category moved = config.categoryOverrides().get(material.id());
            return BlockGroups.matches(selector, material.id(), moved == null ? material.category() : moved);
        }
        return selector.startsWith("#") ? catalog.isTagged(material.index(), selector.substring(1))
                : material.id().equals(selector);
    }

    public Generation generation() {
        return generation;
    }

    public Stats stats() {
        return stats;
    }

    synchronized void apply(ConfigStore.Loaded loaded) {
        generation = new Generation(loaded, generation.catalog);
    }

    /** Compiles the plans again, after a chunk was fixed by hand. */
    synchronized void recompile() {
        generation = new Generation(generation.loaded, generation.catalog);
    }

    // Data pack reloads can change tags.
    synchronized void refreshCatalog() {
        generation = new Generation(generation.loaded, BlockCatalog.snapshot(features));
    }
}
