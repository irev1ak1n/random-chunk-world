package dev.randomchunk.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkPlanTest {
    private static ChunkPlan plan(long seed, Map<Category, WeightRange> ranges, Adjacency adjacency)
            throws Exception {
        return ChunkPlan.compile(seed, Fixtures.widePool(), ranges, Map.of(), Map.of(), Set.of(), adjacency, 32);
    }

    @Test
    void sameSeedGivesSameChunksInAnyOrder() throws Exception {
        ChunkPlan a = Fixtures.plan(42);
        ChunkPlan b = Fixtures.plan(42);
        List<int[]> positions = new ArrayList<>();
        for (int x = -50; x <= 50; x++) {
            for (int z = -50; z <= 50; z++) {
                positions.add(new int[]{x, z});
            }
        }
        Map<Long, String> first = new HashMap<>();
        positions.forEach(p -> first.put(ChunkPlan.key(p[0], p[1]), a.assign(p[0], p[1]).id()));
        Collections.shuffle(positions, new java.util.Random(1));
        for (int[] p : positions) {
            assertEquals(first.get(ChunkPlan.key(p[0], p[1])), b.assign(p[0], p[1]).id());
        }
    }

    @Test
    void parallelEvaluationAgreesWithSequential() throws Exception {
        ChunkPlan sequential = Fixtures.plan(8);
        ChunkPlan shared = Fixtures.plan(8);
        Map<Long, String> expected = new HashMap<>();
        for (int x = -60; x < 60; x++) {
            for (int z = -60; z < 60; z++) {
                expected.put(ChunkPlan.key(x, z), sequential.assign(x, z).id());
            }
        }
        List<Integer> rows = IntStream.range(-60, 60).boxed().collect(java.util.stream.Collectors.toList());
        Collections.shuffle(rows, new java.util.Random(3));
        List<String> mismatches = Collections.synchronizedList(new ArrayList<>());
        rows.parallelStream().forEach(x -> {
            for (int z = 59; z >= -60; z--) {
                if (!shared.assign(x, z).id().equals(expected.get(ChunkPlan.key(x, z)))) {
                    mismatches.add(x + "," + z);
                }
            }
        });
        assertTrue(mismatches.isEmpty(), mismatches.toString());
    }

    @Test
    void negativeAndLargeCoordinatesAreDistinctAndStable() throws Exception {
        ChunkPlan plan = Fixtures.plan(7);
        Set<String> seen = new HashSet<>();
        for (int x = -40; x < 0; x++) {
            for (int z = -40; z < 0; z++) {
                seen.add(plan.assign(x, z).id());
                assertEquals(plan.assign(x, z), plan.assign(x, z));
            }
        }
        assertTrue(seen.size() > 10, "negative quadrant should use many materials");
        assertNotEquals(ChunkPlan.key(-1, 0), ChunkPlan.key(0, -1));
        assertNotEquals(ChunkPlan.key(-1, -1), ChunkPlan.key(0, 0));
        // Large coordinates near the world border still resolve.
        assertEquals(plan.assign(1_800_000, -1_800_000), plan.assign(1_800_000, -1_800_000));
        assertEquals(plan.assign(Integer.MIN_VALUE / 2, Integer.MAX_VALUE / 2),
                plan.assign(Integer.MIN_VALUE / 2, Integer.MAX_VALUE / 2));
    }

    @Test
    void dimensionAndSeedChangeTheLayout() {
        long overworld = ChunkPlan.dimensionSeed(1, "", "minecraft:overworld");
        assertTrue(overworld != ChunkPlan.dimensionSeed(1, "", "minecraft:the_nether"));
        assertTrue(overworld != ChunkPlan.dimensionSeed(2, "", "minecraft:overworld"));
        assertTrue(overworld != ChunkPlan.dimensionSeed(1, "custom", "minecraft:overworld"));
    }

    @Test
    void regionsDrawDifferentWeightsFromTheirRange() throws Exception {
        ChunkPlan plan = Fixtures.plan(5);
        Category[] categories = plan.categories();
        double[] low = new double[categories.length];
        double[] high = new double[categories.length];
        java.util.Arrays.fill(low, Double.MAX_VALUE);
        Set<Double> distinct = new HashSet<>();
        for (int rx = -30; rx < 30; rx++) {
            for (int rz = -30; rz < 30; rz++) {
                double[] weights = plan.regionWeights(rx, rz);
                for (int i = 0; i < weights.length; i++) {
                    low[i] = Math.min(low[i], weights[i]);
                    high[i] = Math.max(high[i], weights[i]);
                    WeightRange range = Preset.CLASSIC.ranges().get(categories[i]);
                    assertTrue(weights[i] >= range.min() && weights[i] <= range.max(), categories[i].key());
                }
                distinct.add(weights[0]);
            }
        }
        assertTrue(distinct.size() > 3000);
        for (int i = 0; i < categories.length; i++) {
            WeightRange range = Preset.CLASSIC.ranges().get(categories[i]);
            if (range.max() > range.min()) {
                // Over 3600 regions the draws should cover nearly the whole range.
                assertTrue(low[i] < range.min() + 0.02 * (range.max() - range.min()), categories[i].key());
                assertTrue(high[i] > range.max() - 0.02 * (range.max() - range.min()), categories[i].key());
            }
        }
    }

    @Test
    void equalMinimumAndMaximumGiveAFixedWeight() throws Exception {
        Map<Category, WeightRange> ranges = new EnumMap<>(Category.class);
        ranges.put(Category.COMMON, WeightRange.fixed(30));
        ranges.put(Category.TNT, WeightRange.fixed(10));
        ChunkPlan plan = plan(11, ranges, Adjacency.none());
        for (int rx = -5; rx < 5; rx++) {
            double[] weights = plan.regionWeights(rx, rx * 3);
            assertEquals(30, weights[0]);
            assertEquals(10, weights[1]);
        }
        int tnt = 0;
        int total = 300 * 300;
        for (int x = 0; x < 300; x++) {
            for (int z = 0; z < 300; z++) {
                if (plan.assign(x, z).category() == Category.TNT) {
                    tnt++;
                }
            }
        }
        assertEquals(0.25, tnt / (double) total, 0.01);
    }

    @Test
    void zeroRangeRemovesACategory() throws Exception {
        for (Category category : Category.values()) {
            assertFalse(Preset.CLASSIC.ranges().get(category).max() < 0);
        }
        // Gravity blocks are off by default and never appear.
        ChunkPlan plan = Fixtures.plan(1);
        for (int x = -80; x < 80; x++) {
            for (int z = -80; z < 80; z++) {
                assertNotEquals(Category.GRAVITY, plan.assign(x, z).category());
            }
        }
        Map<Category, WeightRange> enabled = new EnumMap<>(Preset.CLASSIC.ranges());
        enabled.put(Category.GRAVITY, new WeightRange(20, 20));
        ChunkPlan custom = plan(1, enabled, Adjacency.none());
        boolean seen = false;
        for (int x = -50; x < 50 && !seen; x++) {
            for (int z = -50; z < 50; z++) {
                seen |= custom.assign(x, z).category() == Category.GRAVITY;
            }
        }
        assertTrue(seen, "an administrator can switch gravity materials back on");
    }

    @Test
    void ordinaryMaterialsStayMoreCommonThanDangerousOnes() throws Exception {
        ChunkPlan plan = Fixtures.plan(21);
        Map<Category, Integer> counts = new EnumMap<>(Category.class);
        int total = 400 * 400;
        for (int x = -200; x < 200; x++) {
            for (int z = -200; z < 200; z++) {
                counts.merge(plan.assign(x, z).category(), 1, Integer::sum);
            }
        }
        int ordinary = 0;
        for (Category category : Category.values()) {
            if (category.isPlainSolid()) {
                ordinary += counts.getOrDefault(category, 0);
            }
        }
        assertTrue(ordinary > total * 0.75, "ordinary share " + ordinary / (double) total);
        for (Category special : new Category[]{Category.TNT, Category.WATER, Category.LAVA, Category.VOID}) {
            double share = counts.getOrDefault(special, 0) / (double) total;
            assertTrue(share > 0.005 && share < 0.06, special.key() + " " + share);
        }
    }

    @Test
    void adjacencyRulesHoldEverywhereInBothOrders() throws Exception {
        ChunkPlan plan = Fixtures.plan(77);
        Adjacency rules = plan.adjacency();
        int size = 260;
        Category[][] grid = new Category[size][size];
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                grid[x][z] = plan.assign(x - 130, z - 130).category();
            }
        }
        // A second plan asked in the opposite order must give the same layout.
        ChunkPlan other = Fixtures.plan(77);
        for (int x = size - 1; x >= 0; x--) {
            for (int z = size - 1; z >= 0; z--) {
                assertEquals(grid[x][z], other.assign(x - 130, z - 130).category());
            }
        }
        int checked = 0;
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        int nx = x + dx;
                        int nz = z + dz;
                        if ((dx == 0 && dz == 0) || nx < 0 || nz < 0 || nx >= size || nz >= size) {
                            continue;
                        }
                        assertFalse(rules.conflicts(grid[x][z], grid[nx][nz], dx, dz),
                                grid[x][z] + " and " + grid[nx][nz] + " at " + (x - 130) + "," + (z - 130)
                                        + " offset " + dx + "," + dz);
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked > 1_000_000);
    }

    @Test
    void tntNeverTouchesLavaInfestedOrTntIncludingDiagonals() throws Exception {
        ChunkPlan plan = Fixtures.plan(3);
        int tntChunks = 0;
        for (int x = -150; x < 150; x++) {
            for (int z = -150; z < 150; z++) {
                if (plan.assign(x, z).category() != Category.TNT) {
                    continue;
                }
                tntChunks++;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0) {
                            continue;
                        }
                        Category around = plan.assign(x + dx, z + dz).category();
                        assertFalse(around == Category.TNT || around == Category.LAVA || around == Category.INFESTED,
                                "tnt at " + x + "," + z + " next to " + around);
                    }
                }
            }
        }
        assertTrue(tntChunks > 100);
    }

    @Test
    void movedChunksKeepMaterialDiversity() throws Exception {
        ChunkPlan plan = Fixtures.plan(13);
        Set<String> replacements = new HashSet<>();
        int moved = 0;
        for (int x = -200; x < 200; x++) {
            for (int z = -200; z < 200; z++) {
                ChunkPlan.Decision d = plan.decide(x, z);
                if (d.outcome() == ChunkPlan.Outcome.MOVED_BY_ADJACENCY) {
                    moved++;
                    assertTrue(d.result().category().isPlainSolid());
                    assertTrue(d.blocker() != null);
                    replacements.add(d.result().id());
                }
            }
        }
        assertTrue(moved > 20, "moved " + moved);
        assertTrue(replacements.size() > 8, "replacements " + replacements.size());
    }

    @Test
    void safeAlternativeIsPlainSolidAndStable() throws Exception {
        ChunkPlan plan = Fixtures.plan(15);
        Set<String> seen = new HashSet<>();
        for (int x = -60; x < 60; x++) {
            for (int z = -60; z < 60; z++) {
                Material safe = plan.safeAlternative(x, z);
                assertTrue(safe.category().isPlainSolid());
                assertEquals(safe, plan.safeAlternative(x, z));
                seen.add(safe.id());
            }
        }
        assertTrue(seen.size() > 15);
    }

    @Test
    void adjacencyCanBeSwitchedOffOrMadeStricter() throws Exception {
        Map<Category, WeightRange> ranges = Preset.EXTREME.ranges();
        ChunkPlan off = plan(4, ranges, Adjacency.none());
        boolean touching = false;
        for (int x = -60; x < 60 && !touching; x++) {
            for (int z = -60; z < 60; z++) {
                touching |= off.assign(x, z).category() == Category.TNT
                        && off.assign(x + 1, z).category() == Category.LAVA;
            }
        }
        assertTrue(touching, "without protection the extreme preset puts TNT beside lava");

        Map<String, Integer> wide = new HashMap<>(Adjacency.defaultRules());
        wide.put("tnt-lava", 4);
        ChunkPlan strict = plan(4, ranges, Adjacency.of(true, true, wide));
        for (int x = -80; x < 80; x++) {
            for (int z = -80; z < 80; z++) {
                if (strict.assign(x, z).category() != Category.TNT) {
                    continue;
                }
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        assertNotEquals(Category.LAVA, strict.assign(x + dx, z + dz).category());
                    }
                }
            }
        }
    }

    @Test
    void forcedAndSafeChunks() throws Exception {
        Material tnt = Fixtures.pool().get(8);
        Map<Long, Material> forced = Map.of(ChunkPlan.key(3, -4), tnt);
        Map<Category, WeightRange> ranges = Map.of(Category.TNT, WeightRange.fixed(1),
                Category.COMMON, WeightRange.fixed(1));
        ChunkPlan plan = ChunkPlan.compile(5, Fixtures.pool(), ranges, Map.of(), forced,
                Set.of(ChunkPlan.key(0, 0), ChunkPlan.key(1, 1)), Adjacency.none(), 32);
        assertEquals("minecraft:tnt", plan.assign(3, -4).id());
        for (int i = 0; i < 100; i++) {
            ChunkPlan safe = ChunkPlan.compile(i, Fixtures.pool(), ranges, Map.of(), Map.of(),
                    Set.of(ChunkPlan.key(0, 0)), Adjacency.none(), 32);
            assertTrue(safe.assign(0, 0).category().isPlainSolid());
        }
    }

    @Test
    void emptyPoolIsRejected() {
        assertThrows(ChunkPlan.EmptyPoolException.class, () -> ChunkPlan.compile(1, Fixtures.pool(),
                Map.of(Category.COMMON, WeightRange.ZERO), Map.of(), Map.of(), Set.of(), Adjacency.none(), 32));
        assertThrows(ChunkPlan.EmptyPoolException.class, () -> ChunkPlan.compile(1, List.of(),
                Preset.CLASSIC.ranges(), Map.of(), Map.of(), Set.of(), Adjacency.none(), 32));
    }

    @Test
    void invalidRangesAndRegionSizesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new WeightRange(5, 1));
        assertThrows(IllegalArgumentException.class, () -> new WeightRange(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> ChunkPlan.compile(1, Fixtures.pool(),
                Preset.CLASSIC.ranges(), Map.of(), Map.of(), Set.of(), Adjacency.none(), 0));
    }
}
