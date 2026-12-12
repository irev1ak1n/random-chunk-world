package dev.randomchunk.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Decides which material a chunk is made of. A pure function of the seed and the chunk position. */
public final class ChunkPlan {
    private static final long CATEGORY_SALT = Hashing.string("rcw:category");
    private static final long MATERIAL_SALT = Hashing.string("rcw:material");
    private static final long SAFE_SALT = Hashing.string("rcw:safe");

    private final long seed;
    private final WeightedTable categories;
    private final EnumMap<Category, WeightedTable> tables;
    private final List<Material> materials;
    private final WeightedTable safeTable;
    private final Map<Long, Material> forced;
    private final Set<Long> safeChunks;

    private ChunkPlan(long seed, List<Material> materials, WeightedTable categories,
                      EnumMap<Category, WeightedTable> tables, WeightedTable safeTable,
                      Map<Long, Material> forced, Set<Long> safeChunks) {
        this.seed = seed;
        this.materials = materials;
        this.categories = categories;
        this.tables = tables;
        this.safeTable = safeTable;
        this.forced = forced;
        this.safeChunks = safeChunks;
    }

    public static final class EmptyPoolException extends Exception {
        public EmptyPoolException(String message) {
            super(message);
        }
    }

    public static long dimensionSeed(long worldSeed, String customSeed, String dimension) {
        long state = Hashing.combine(Hashing.mix(worldSeed), Hashing.string(customSeed));
        return Hashing.combine(state, Hashing.string(dimension));
    }

    public static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    /**
     * @param candidates       every material that may appear, already filtered
     * @param categoryWeights  weight of each category; zero removes it
     * @param materialWeights  weight of a material inside its category, default 1
     * @param forced           chunks with a fixed material, used by tests
     * @param safeChunks       chunks that must be plain solid terrain
     */
    public static ChunkPlan compile(long seed, List<Material> candidates, Map<Category, Double> categoryWeights,
                                    Map<String, Double> materialWeights, Map<Long, Material> forced,
                                    Set<Long> safeChunks) throws EmptyPoolException {
        // Sorted by id so the result does not depend on registry numbering or mod load order.
        List<Material> materials = candidates.stream().filter(m -> materialWeights.getOrDefault(m.id(), 1.0) > 0)
                .sorted(Comparator.comparing(Material::id)).toList();
        EnumMap<Category, List<Integer>> grouped = new EnumMap<>(Category.class);
        for (int i = 0; i < materials.size(); i++) {
            grouped.computeIfAbsent(materials.get(i).category(), c -> new ArrayList<>()).add(i);
        }

        List<Integer> usable = new ArrayList<>();
        List<Double> usableWeights = new ArrayList<>();
        EnumMap<Category, WeightedTable> tables = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            double weight = categoryWeights.getOrDefault(category, 0.0);
            List<Integer> group = grouped.get(category);
            if (!(weight > 0) || group == null) {
                continue;
            }
            tables.put(category, table(materials, group, materialWeights));
            usable.add(category.ordinal());
            usableWeights.add(weight);
        }
        if (usable.isEmpty()) {
            throw new EmptyPoolException("no chunk category has both a positive weight and at least one material");
        }

        // Re-rolls for chunks that must not be hazardous, drawn from the plain solid materials.
        List<Integer> plain = new ArrayList<>();
        for (int i = 0; i < materials.size(); i++) {
            if (materials.get(i).category().isPlainSolid()) {
                plain.add(i);
            }
        }
        WeightedTable safe = plain.isEmpty() ? null : table(materials, plain, materialWeights);

        return new ChunkPlan(seed, materials,
                new WeightedTable(usable.stream().mapToInt(Integer::intValue).toArray(),
                        usableWeights.stream().mapToDouble(Double::doubleValue).toArray()),
                tables, safe, Map.copyOf(forced), Set.copyOf(safeChunks));
    }

    private static WeightedTable table(List<Material> all, List<Integer> group, Map<String, Double> materialWeights) {
        int[] values = new int[group.size()];
        double[] weights = new double[group.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = group.get(i);
            weights[i] = materialWeights.getOrDefault(all.get(values[i]).id(), 1.0);
        }
        return new WeightedTable(values, weights);
    }

    public Material assign(int chunkX, int chunkZ) {
        long key = key(chunkX, chunkZ);
        Material fixed = forced.get(key);
        if (fixed != null) {
            return fixed;
        }
        long hash = Hashing.position(seed, chunkX, 0, chunkZ);
        Material rolled = pick(hash);
        if (safeChunks.contains(key) && safeTable != null && !rolled.category().isPlainSolid()) {
            return materials.get(safeTable.sample(Hashing.combine(hash, SAFE_SALT)));
        }
        return rolled;
    }

    private Material pick(long hash) {
        Category category = Category.values()[categories.sample(Hashing.combine(hash, CATEGORY_SALT))];
        return materials.get(tables.get(category).sample(Hashing.combine(hash, MATERIAL_SALT)));
    }

    public double probabilityOf(Category category) {
        return categories.probabilityOf(category.ordinal());
    }

    public List<Material> materials() {
        return materials;
    }
}
