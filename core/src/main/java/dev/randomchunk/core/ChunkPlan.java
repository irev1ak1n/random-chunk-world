package dev.randomchunk.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides which material a chunk is made of. A pure function of the seed, the configuration and the chunk
 * position: no chunk ever has to be generated, loaded or looked at first.
 *
 * <p>Each region of chunks draws its own weight for every category, a chunk then draws a category and a
 * material from that regional table, and finally the adjacency rules may replace a hazardous candidate with
 * a plain solid one.
 */
public final class ChunkPlan {
    private static final long CATEGORY_SALT = Hashing.string("rcw:category");
    private static final long MATERIAL_SALT = Hashing.string("rcw:material");
    private static final long SAFE_SALT = Hashing.string("rcw:safe");
    private static final long REGION_SALT = Hashing.string("rcw:region");
    private static final long PRIORITY_SALT = Hashing.string("rcw:priority");
    private static final int REGION_CACHE_LIMIT = 16_384;

    private final long seed;
    private final int regionSize;
    private final List<Material> materials;
    private final Category[] usable;
    private final WeightRange[] ranges;
    private final EnumMap<Category, WeightedTable> tables;
    private final Adjacency adjacency;
    private final Map<Long, Material> forced;
    private final Set<Long> safeChunks;
    private final boolean hasSafe;
    private final ConcurrentHashMap<Long, double[]> regions = new ConcurrentHashMap<>();

    private ChunkPlan(long seed, int regionSize, List<Material> materials, Category[] usable, WeightRange[] ranges,
                      EnumMap<Category, WeightedTable> tables, Adjacency adjacency, Map<Long, Material> forced,
                      Set<Long> safeChunks) {
        this.seed = seed;
        this.regionSize = regionSize;
        this.materials = materials;
        this.usable = usable;
        this.ranges = ranges;
        this.tables = tables;
        this.adjacency = adjacency;
        this.forced = forced;
        this.safeChunks = safeChunks;
        boolean plain = false;
        for (Category category : usable) {
            plain |= category.isPlainSolid();
        }
        this.hasSafe = plain;
    }

    public static final class EmptyPoolException extends Exception {
        public EmptyPoolException(String message) {
            super(message);
        }
    }

    /** How a chunk's material came about, for the inspect command and the statistics. */
    public enum Outcome {
        DRAWN, FORCED, SAFE_CHUNK, MOVED_BY_ADJACENCY
    }

    /**
     * @param drawn    what the regional table gave this chunk
     * @param result   the final material
     * @param blocker  the neighbouring candidate that caused a move, or null
     * @param regionX  the region this chunk belongs to
     * @param weight   this region's weight for the final category
     * @param total    the sum of this region's weights
     */
    public record Decision(Material drawn, Material result, Outcome outcome, Material blocker, int blockerX,
                           int blockerZ, int regionX, int regionZ, double weight, double total) {
    }

    public static long dimensionSeed(long worldSeed, String customSeed, String dimension) {
        long state = Hashing.combine(Hashing.mix(worldSeed), Hashing.string(customSeed));
        return Hashing.combine(state, Hashing.string(dimension));
    }

    public static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    /**
     * @param candidates      every material that may appear, already filtered
     * @param ranges          weight range of each category; a range ending at zero removes the category
     * @param materialWeights weight of a material inside its category, default 1
     * @param forced          chunks with a fixed material, used by tests
     * @param safeChunks      chunks that must be plain solid terrain
     * @param regionSize      side of a distribution region, in chunks
     */
    public static ChunkPlan compile(long seed, List<Material> candidates, Map<Category, WeightRange> ranges,
                                    Map<String, Double> materialWeights, Map<Long, Material> forced,
                                    Set<Long> safeChunks, Adjacency adjacency, int regionSize)
            throws EmptyPoolException {
        if (regionSize < 1) {
            throw new IllegalArgumentException("region size must be at least 1");
        }
        // Sorted by id so the result does not depend on registry numbering or mod load order.
        List<Material> materials = candidates.stream().filter(m -> materialWeights.getOrDefault(m.id(), 1.0) > 0)
                .sorted(Comparator.comparing(Material::id)).toList();
        EnumMap<Category, List<Integer>> grouped = new EnumMap<>(Category.class);
        for (int i = 0; i < materials.size(); i++) {
            grouped.computeIfAbsent(materials.get(i).category(), c -> new ArrayList<>()).add(i);
        }

        List<Category> usable = new ArrayList<>();
        EnumMap<Category, WeightedTable> tables = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            WeightRange range = ranges.getOrDefault(category, WeightRange.ZERO);
            List<Integer> group = grouped.get(category);
            if (range.isZero() || group == null) {
                continue;
            }
            tables.put(category, table(materials, group, materialWeights));
            usable.add(category);
        }
        if (usable.isEmpty()) {
            throw new EmptyPoolException("no chunk category has both a positive weight and at least one material");
        }
        WeightRange[] ordered = new WeightRange[usable.size()];
        for (int i = 0; i < ordered.length; i++) {
            ordered[i] = ranges.get(usable.get(i));
        }
        return new ChunkPlan(seed, regionSize, materials, usable.toArray(Category[]::new), ordered, tables,
                adjacency, Map.copyOf(forced), Set.copyOf(safeChunks));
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

    /** The material this chunk is made of. */
    public Material assign(int chunkX, int chunkZ) {
        return decide(chunkX, chunkZ).result();
    }

    public Decision decide(int chunkX, int chunkZ) {
        int regionX = Math.floorDiv(chunkX, regionSize);
        int regionZ = Math.floorDiv(chunkZ, regionSize);
        double[] weights = regionWeights(regionX, regionZ);
        double total = 0;
        for (double w : weights) {
            total += w;
        }
        Material fixed = forced.get(key(chunkX, chunkZ));
        if (fixed != null) {
            return new Decision(fixed, fixed, Outcome.FORCED, null, 0, 0, regionX, regionZ,
                    weightOf(weights, fixed.category()), total);
        }
        Material drawn = draw(chunkX, chunkZ, weights);
        Material candidate = candidate(chunkX, chunkZ, drawn);
        Outcome outcome = candidate == drawn ? Outcome.DRAWN : Outcome.SAFE_CHUNK;
        Material result = candidate;
        Material blocker = null;
        int blockerX = 0;
        int blockerZ = 0;

        if (adjacency.restricts(candidate.category()) && hasSafe) {
            int reach = adjacency.reach();
            long mine = priority(chunkX, chunkZ);
            search:
            for (int dx = -reach + 1; dx < reach; dx++) {
                for (int dz = -reach + 1; dz < reach; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    Material other = candidateAt(chunkX + dx, chunkZ + dz);
                    if (adjacency.conflicts(candidate.category(), other.category(), dx, dz)
                            && outranks(chunkX + dx, chunkZ + dz, mine, chunkX, chunkZ)) {
                        blocker = other;
                        blockerX = chunkX + dx;
                        blockerZ = chunkZ + dz;
                        break search;
                    }
                }
            }
            if (blocker != null) {
                result = safeMaterial(chunkX, chunkZ, weights);
                outcome = Outcome.MOVED_BY_ADJACENCY;
            }
        }
        return new Decision(drawn, result, outcome, blocker, blockerX, blockerZ, regionX, regionZ,
                weightOf(weights, result.category()), total);
    }

    /** The material a chunk gets when it may not be what it drew: always plain solid, never one fixed block. */
    public Material safeAlternative(int chunkX, int chunkZ) {
        int regionX = Math.floorDiv(chunkX, regionSize);
        int regionZ = Math.floorDiv(chunkZ, regionSize);
        return hasSafe ? safeMaterial(chunkX, chunkZ, regionWeights(regionX, regionZ)) : candidateAt(chunkX, chunkZ);
    }

    // What a neighbour would be before the adjacency rules; chunk fixed by tests or safety count as they are.
    private Material candidateAt(int chunkX, int chunkZ) {
        Material fixed = forced.get(key(chunkX, chunkZ));
        if (fixed != null) {
            return fixed;
        }
        double[] weights = regionWeights(Math.floorDiv(chunkX, regionSize), Math.floorDiv(chunkZ, regionSize));
        return candidate(chunkX, chunkZ, draw(chunkX, chunkZ, weights));
    }

    private Material candidate(int chunkX, int chunkZ, Material drawn) {
        if (hasSafe && !drawn.category().isPlainSolid() && safeChunks.contains(key(chunkX, chunkZ))) {
            return safeMaterial(chunkX, chunkZ, regionWeights(Math.floorDiv(chunkX, regionSize),
                    Math.floorDiv(chunkZ, regionSize)));
        }
        return drawn;
    }

    // Forced chunks never give way; otherwise the larger hash wins, and the position settles a tie.
    private boolean outranks(int otherX, int otherZ, long mine, int myX, int myZ) {
        if (forced.containsKey(key(otherX, otherZ))) {
            return true;
        }
        int order = Long.compareUnsigned(priority(otherX, otherZ), mine);
        return order != 0 ? order > 0 : key(otherX, otherZ) > key(myX, myZ);
    }

    private long priority(int chunkX, int chunkZ) {
        return Hashing.position(seed ^ PRIORITY_SALT, chunkX, 0, chunkZ);
    }

    private Material draw(int chunkX, int chunkZ, double[] weights) {
        long hash = Hashing.position(seed, chunkX, 0, chunkZ);
        Category category = usable[pickIndex(weights, null, Hashing.combine(hash, CATEGORY_SALT))];
        return materials.get(tables.get(category).sample(Hashing.combine(hash, MATERIAL_SALT)));
    }

    private Material safeMaterial(int chunkX, int chunkZ, double[] weights) {
        long hash = Hashing.position(seed ^ SAFE_SALT, chunkX, 0, chunkZ);
        Category category = usable[pickIndex(weights, Category::isPlainSolid, Hashing.combine(hash, CATEGORY_SALT))];
        return materials.get(tables.get(category).sample(Hashing.combine(hash, MATERIAL_SALT)));
    }

    private interface Filter {
        boolean accepts(Category category);
    }

    // Cumulative walk over at most a dozen categories.
    private int pickIndex(double[] weights, Filter filter, long hash) {
        double total = 0;
        for (int i = 0; i < weights.length; i++) {
            if (filter == null || filter.accepts(usable[i])) {
                total += weights[i];
            }
        }
        if (total <= 0) {
            // Every drawn weight was zero; fall back to the first category that qualifies.
            for (int i = 0; i < weights.length; i++) {
                if (filter == null || filter.accepts(usable[i])) {
                    return i;
                }
            }
            return 0;
        }
        double point = Hashing.unit(hash) * total;
        int last = 0;
        for (int i = 0; i < weights.length; i++) {
            if (filter != null && !filter.accepts(usable[i]) || weights[i] <= 0) {
                continue;
            }
            last = i;
            point -= weights[i];
            if (point < 0) {
                return i;
            }
        }
        return last;
    }

    private double weightOf(double[] weights, Category category) {
        for (int i = 0; i < usable.length; i++) {
            if (usable[i] == category) {
                return weights[i];
            }
        }
        return 0;
    }

    /** The weight every usable category has in one region, in the order of {@link #categories()}. */
    public double[] regionWeights(int regionX, int regionZ) {
        long key = key(regionX, regionZ);
        double[] cached = regions.get(key);
        if (cached != null) {
            return cached;
        }
        double[] weights = new double[usable.length];
        for (int i = 0; i < weights.length; i++) {
            double unit = Hashing.unit(Hashing.position(seed ^ REGION_SALT, regionX, usable[i].ordinal(), regionZ));
            weights[i] = ranges[i].at(unit);
        }
        if (regions.size() >= REGION_CACHE_LIMIT) {
            regions.clear();
        }
        regions.put(key, weights);
        return weights;
    }

    public Category[] categories() {
        return usable.clone();
    }

    public int regionSize() {
        return regionSize;
    }

    public Adjacency adjacency() {
        return adjacency;
    }

    /** Expected chance of a category before regional variation: the share of the mean weights. */
    public double probabilityOf(Category category) {
        double total = 0;
        double mine = 0;
        for (int i = 0; i < usable.length; i++) {
            total += ranges[i].mean();
            if (usable[i] == category) {
                mine = ranges[i].mean();
            }
        }
        return total <= 0 ? 0 : mine / total;
    }

    public List<Material> materials() {
        return materials;
    }
}
