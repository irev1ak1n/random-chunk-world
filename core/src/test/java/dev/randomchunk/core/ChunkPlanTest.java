package dev.randomchunk.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkPlanTest {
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
        Map<Long, String> first = new java.util.HashMap<>();
        positions.forEach(p -> first.put(ChunkPlan.key(p[0], p[1]), a.assign(p[0], p[1]).id()));
        Collections.shuffle(positions, new java.util.Random(1));
        for (int[] p : positions) {
            assertEquals(first.get(ChunkPlan.key(p[0], p[1])), b.assign(p[0], p[1]).id());
        }
    }

    @Test
    void negativeCoordinatesAreDistinctAndStable() throws Exception {
        ChunkPlan plan = Fixtures.plan(7);
        Set<String> seen = new java.util.HashSet<>();
        for (int x = -40; x < 0; x++) {
            for (int z = -40; z < 0; z++) {
                seen.add(plan.assign(x, z).id());
                assertEquals(plan.assign(x, z), plan.assign(x, z));
            }
        }
        assertTrue(seen.size() > 5, "negative quadrant should use several materials");
        assertTrue(ChunkPlan.key(-1, 0) != ChunkPlan.key(0, -1));
        assertTrue(ChunkPlan.key(-1, -1) != ChunkPlan.key(0, 0));
    }

    @Test
    void dimensionAndSeedChangeTheLayout() {
        long overworld = ChunkPlan.dimensionSeed(1, "", "minecraft:overworld");
        assertTrue(overworld != ChunkPlan.dimensionSeed(1, "", "minecraft:the_nether"));
        assertTrue(overworld != ChunkPlan.dimensionSeed(2, "", "minecraft:overworld"));
        assertTrue(overworld != ChunkPlan.dimensionSeed(1, "custom", "minecraft:overworld"));
    }

    @Test
    void categoryFrequenciesFollowTheWeights() throws Exception {
        ChunkPlan plan = Fixtures.plan(99);
        EnumMap<Category, Integer> counts = new EnumMap<>(Category.class);
        int total = 200 * 200;
        for (int x = 0; x < 200; x++) {
            for (int z = 0; z < 200; z++) {
                counts.merge(plan.assign(x, z).category(), 1, Integer::sum);
            }
        }
        // The fixture pool has no decorative or hazardous blocks, so those weights drop out.
        double present = Preset.CLASSIC.weights().entrySet().stream()
                .filter(e -> e.getKey() != Category.DECORATIVE && e.getKey() != Category.HAZARDOUS)
                .mapToDouble(Map.Entry::getValue).sum();
        for (Category category : Category.values()) {
            if (category == Category.DECORATIVE || category == Category.HAZARDOUS) {
                assertEquals(0, counts.getOrDefault(category, 0));
                continue;
            }
            double expected = Preset.CLASSIC.weights().get(category) / present;
            double actual = counts.getOrDefault(category, 0) / (double) total;
            assertEquals(expected, actual, 0.01, category.key());
        }
    }

    @Test
    void forcedAndSafeChunks() throws Exception {
        Material tnt = Fixtures.pool().get(8);
        Map<Long, Material> forced = Map.of(ChunkPlan.key(3, -4), tnt);
        ChunkPlan plan = ChunkPlan.compile(5, Fixtures.pool(), Map.of(Category.TNT, 1.0, Category.COMMON, 1.0),
                Map.of(), forced, Set.of(ChunkPlan.key(0, 0), ChunkPlan.key(1, 1)));
        assertEquals("minecraft:tnt", plan.assign(3, -4).id());
        for (int i = 0; i < 100; i++) {
            long seed = i;
            ChunkPlan safe = ChunkPlan.compile(seed, Fixtures.pool(), Map.of(Category.TNT, 1.0, Category.COMMON, 1.0),
                    Map.of(), Map.of(), Set.of(ChunkPlan.key(0, 0)));
            assertTrue(safe.assign(0, 0).category().isPlainSolid());
        }
    }

    @Test
    void emptyPoolIsRejected() {
        assertThrows(ChunkPlan.EmptyPoolException.class, () -> ChunkPlan.compile(1, Fixtures.pool(),
                Map.of(Category.COMMON, 0.0), Map.of(), Map.of(), Set.of()));
        assertThrows(ChunkPlan.EmptyPoolException.class, () -> ChunkPlan.compile(1, List.of(),
                Preset.CLASSIC.weights(), Map.of(), Map.of(), Set.of()));
    }
}
