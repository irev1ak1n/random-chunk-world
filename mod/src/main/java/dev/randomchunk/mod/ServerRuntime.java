package dev.randomchunk.mod;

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
            for (ModConfig.Forced entry : config.forcedChunks()) {
                if (!entry.dimension().equals(dimension)) {
                    continue;
                }
                Material material = catalog.candidates().stream()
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
                return Optional.of(new Plan(ChunkPlan.compile(seed, pool, config.rangesFor(settings),
                        config.materialWeights(), forced, safe, config.adjacency(), config.regionSize()), null));
            } catch (ChunkPlan.EmptyPoolException e) {
                RandomChunkWorld.LOGGER.error("{}: {}; this dimension will not be randomized", dimension,
                        e.getMessage());
                return Optional.of(new Plan(null, e.getMessage()));
            }
        }

        private boolean allowed(ModConfig config, Material material, String dimension) {
            if (material.category() == Category.WATER && dimension.equals(NETHER) && !config.waterInNether()) {
                return false;
            }
            int index = material.index();
            for (String selector : config.blacklist()) {
                if (matches(index, material.id(), selector)) {
                    return false;
                }
            }
            boolean special = material.category() == Category.WATER || material.category() == Category.LAVA
                    || material.category() == Category.VOID || material.category() == Category.TNT;
            if (special || config.whitelist().isEmpty()) {
                return true;
            }
            for (String selector : config.whitelist()) {
                if (matches(index, material.id(), selector)) {
                    return true;
                }
            }
            return false;
        }

        private boolean matches(int index, String id, String selector) {
            return selector.startsWith("#") ? catalog.isTagged(index, selector.substring(1)) : id.equals(selector);
        }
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

    // Data pack reloads can change tags.
    synchronized void refreshCatalog() {
        generation = new Generation(generation.loaded, BlockCatalog.snapshot(features));
    }
}
