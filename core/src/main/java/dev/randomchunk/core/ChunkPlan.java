package dev.randomchunk.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Decides which material a chunk is made of. A pure function of the seed, the configuration and the chunk
 * position: no chunk ever has to be generated, loaded or looked at first.
 *
 * <p>Every material in the pool has the same weight (1 unless the configuration changes it), so each one is
 * equally likely whatever its category. After the draw only the adjacency rules may replace a hazardous
 * candidate with a plain solid one; they never make a special chunk more likely.
 */
public final class ChunkPlan {
    private static final long MATERIAL_SALT = Hashing.string("rcw:material");
    private static final long SAFE_SALT = Hashing.string("rcw:safe");
    private static final long PRIORITY_SALT = Hashing.string("rcw:priority");

    private final long seed;
    private final List<Material> materials;
    private final double[] weights;
    private final double totalWeight;
    private final WeightedTable table;
    private final Material[] plain;
    private final WeightedTable plainTable;
    private final Adjacency adjacency;
    private final Map<Long, Material> forced;
    private final Set<Long> safeChunks;

    private ChunkPlan(long seed, List<Material> materials, double[] weights, WeightedTable table, Material[] plain,
                      WeightedTable plainTable, Adjacency adjacency, Map<Long, Material> forced,
                      Set<Long> safeChunks) {
        this.seed = seed;
        this.materials = materials;
        this.weights = weights;
        double sum = 0;
        for (double w : weights) {
            sum += w;
        }
        this.totalWeight = sum;
        this.table = table;
        this.plain = plain;
        this.plainTable = plainTable;
        this.adjacency = adjacency;
        this.forced = forced;
        this.safeChunks = safeChunks;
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
     * @param drawn    what the draw gave this chunk
     * @param result   the final material
     * @param blocker  the neighbouring candidate that caused a move, or null
     * @param weight   the weight of the final material
     * @param total    the sum of the weights of the whole pool
     */
    public record Decision(Material drawn, Material result, Outcome outcome, Material blocker, int blockerX,
                           int blockerZ, double weight, double total) {
    }

    public static long dimensionSeed(long worldSeed, String customSeed, String dimension) {
        long state = Hashing.combine(Hashing.mix(worldSeed), Hashing.string(customSeed));
        return Hashing.combine(state, Hashing.string(dimension));
    }

    public static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    /**
     * @param candidates      every material that may appear, already filtered; each appears once
     * @param materialWeights weight of a material, default 1; zero removes it
     * @param forced          chunks with a fixed material, used by tests
     * @param safeChunks      chunks that must be plain solid terrain
     */
    public static ChunkPlan compile(long seed, List<Material> candidates, Map<String, Double> materialWeights,
                                    Map<Long, Material> forced, Set<Long> safeChunks, Adjacency adjacency)
            throws EmptyPoolException {
        // Sorted by id so the result does not depend on registry numbering or mod load order.
        List<Material> materials = candidates.stream().filter(m -> materialWeights.getOrDefault(m.id(), 1.0) > 0)
                .sorted(Comparator.comparing(Material::id)).toList();
        if (materials.isEmpty()) {
            throw new EmptyPoolException("no material is left in the pool");
        }
        double[] weights = new double[materials.size()];
        int[] all = new int[weights.length];
        List<Integer> solid = new ArrayList<>();
        for (int i = 0; i < weights.length; i++) {
            weights[i] = materialWeights.getOrDefault(materials.get(i).id(), 1.0);
            all[i] = i;
            if (materials.get(i).category().isPlainSolid()) {
                solid.add(i);
            }
        }
        Material[] plain = new Material[solid.size()];
        int[] plainIndex = new int[plain.length];
        double[] plainWeights = new double[plain.length];
        for (int i = 0; i < plain.length; i++) {
            plainIndex[i] = i;
            plain[i] = materials.get(solid.get(i));
            plainWeights[i] = weights[solid.get(i)];
        }
        WeightedTable plainTable = plain.length == 0 ? null : new WeightedTable(plainIndex, plainWeights);
        return new ChunkPlan(seed, materials, weights, new WeightedTable(all, weights), plain, plainTable,
                adjacency, Map.copyOf(forced), Set.copyOf(safeChunks));
    }

    /** The material this chunk is made of. */
    public Material assign(int chunkX, int chunkZ) {
        return decide(chunkX, chunkZ).result();
    }

    public Decision decide(int chunkX, int chunkZ) {
        Material fixed = forced.get(key(chunkX, chunkZ));
        if (fixed != null) {
            return new Decision(fixed, fixed, Outcome.FORCED, null, 0, 0, weightOf(fixed), totalWeight);
        }
        Material drawn = draw(chunkX, chunkZ);
        Material candidate = candidate(chunkX, chunkZ, drawn);
        Outcome outcome = candidate == drawn ? Outcome.DRAWN : Outcome.SAFE_CHUNK;
        Material result = candidate;
        Material blocker = null;
        int blockerX = 0;
        int blockerZ = 0;

        if (adjacency.restricts(candidate.category()) && plain.length > 0) {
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
                result = safeMaterial(chunkX, chunkZ);
                outcome = Outcome.MOVED_BY_ADJACENCY;
            }
        }
        return new Decision(drawn, result, outcome, blocker, blockerX, blockerZ, weightOf(result), totalWeight);
    }

    /** The material a chunk gets when it may not be what it drew: always plain solid, never one fixed block. */
    public Material safeAlternative(int chunkX, int chunkZ) {
        return plain.length > 0 ? safeMaterial(chunkX, chunkZ) : candidateAt(chunkX, chunkZ);
    }

    // What a neighbour would be before the adjacency rules; chunk fixed by tests or safety count as they are.
    private Material candidateAt(int chunkX, int chunkZ) {
        Material fixed = forced.get(key(chunkX, chunkZ));
        if (fixed != null) {
            return fixed;
        }
        return candidate(chunkX, chunkZ, draw(chunkX, chunkZ));
    }

    private Material candidate(int chunkX, int chunkZ, Material drawn) {
        if (plain.length > 0 && !drawn.category().isPlainSolid() && safeChunks.contains(key(chunkX, chunkZ))) {
            return safeMaterial(chunkX, chunkZ);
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

    /** One draw from the whole pool: every material has its own weight, whatever its category. */
    private Material draw(int chunkX, int chunkZ) {
        long hash = Hashing.position(seed, chunkX, 0, chunkZ);
        return materials.get(table.sample(Hashing.combine(hash, MATERIAL_SALT)));
    }

    private Material safeMaterial(int chunkX, int chunkZ) {
        long hash = Hashing.position(seed ^ SAFE_SALT, chunkX, 0, chunkZ);
        return plain[plainTable.sample(Hashing.combine(hash, MATERIAL_SALT))];
    }

    private double weightOf(Material material) {
        int index = java.util.Collections.binarySearch(materials, material, Comparator.comparing(Material::id));
        return index >= 0 ? weights[index] : 0;
    }

    /** Every ordinary solid material in the pool, for choosing a new one by hand. */
    public List<Material> plainMaterials() {
        return List.of(plain);
    }

    public Adjacency adjacency() {
        return adjacency;
    }

    /** The chance that a draw gives this material, before the adjacency rules; zero if it is not in the pool. */
    public double probabilityOf(Material material) {
        return totalWeight <= 0 ? 0 : weightOf(material) / totalWeight;
    }

    public List<Material> materials() {
        return materials;
    }
}
