package dev.randomchunk.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Samples the real material catalogs of both Minecraft versions: no chunk is generated, only the plan is asked.
 * The numbers go to build/frequency-report-VERSION.md and are checked against loose limits.
 */
class FrequencyReportTest {
    private static final long[] SEEDS = {1L, 42L, 8675309L, -77L, 123456789012345L, 7L, 99L, -9_000_000_000L};
    private static final int WINDOW = 64;
    private static final Category[] SPECIAL = {Category.TNT, Category.WATER, Category.LAVA, Category.VOID,
            Category.INFESTED, Category.HAZARDOUS};

    private static List<Material> catalog(String version) throws IOException {
        try (InputStream in = FrequencyReportTest.class.getResourceAsStream("/catalog-" + version + ".txt")) {
            if (in == null) {
                return null;
            }
            List<Material> materials = new ArrayList<>();
            int index = 0;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String[] parts = line.trim().split(" ");
                if (parts.length == 2) {
                    materials.add(new Material(parts[0], Category.byKey(parts[1]).orElseThrow(), index++));
                }
            }
            return materials;
        }
    }

    private record Sample(long total, long[] drawn, long[] result, long[] moved, double[] regionMin,
                          double[] regionMax, Map<String, Long> special, long adjacencyViolations) {
    }

    private static Sample sample(List<Material> pool, Preset preset) throws Exception {
        int size = Category.values().length;
        long[] drawn = new long[size];
        long[] result = new long[size];
        long[] moved = new long[size];
        double[] regionMin = new double[size];
        double[] regionMax = new double[size];
        java.util.Arrays.fill(regionMin, 1);
        Map<String, Long> special = new HashMap<>();
        long total = 0;
        long violations = 0;
        for (long seed : SEEDS) {
            ChunkPlan plan = ChunkPlan.compile(seed, pool, preset.ranges(), Map.of(), Map.of(), Set.of(),
                    Adjacency.of(true, true, Adjacency.defaultRules()), 32);
            Category[][] grid = new Category[2 * WINDOW][2 * WINDOW];
            long[][] perRegion = new long[(2 * WINDOW / 32) * (2 * WINDOW / 32)][size];
            for (int x = -WINDOW; x < WINDOW; x++) {
                for (int z = -WINDOW; z < WINDOW; z++) {
                    ChunkPlan.Decision d = plan.decide(x, z);
                    drawn[d.drawn().category().ordinal()]++;
                    result[d.result().category().ordinal()]++;
                    if (d.outcome() == ChunkPlan.Outcome.MOVED_BY_ADJACENCY) {
                        moved[d.drawn().category().ordinal()]++;
                    }
                    for (Category c : SPECIAL) {
                        if (d.result().category() == c) {
                            special.merge(d.result().id(), 1L, Long::sum);
                        }
                    }
                    grid[x + WINDOW][z + WINDOW] = d.result().category();
                    int region = ((x + WINDOW) / 32) * (2 * WINDOW / 32) + (z + WINDOW) / 32;
                    perRegion[region][d.result().category().ordinal()]++;
                    total++;
                }
            }
            for (long[] counts : perRegion) {
                for (int c = 0; c < size; c++) {
                    double share = counts[c] / 1024.0;
                    regionMin[c] = Math.min(regionMin[c], share);
                    regionMax[c] = Math.max(regionMax[c], share);
                }
            }
            Adjacency rules = plan.adjacency();
            for (int x = 0; x < grid.length; x++) {
                for (int z = 0; z < grid.length; z++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            int nx = x + dx;
                            int nz = z + dz;
                            if ((dx != 0 || dz != 0) && nx >= 0 && nz >= 0 && nx < grid.length && nz < grid.length
                                    && rules.conflicts(grid[x][z], grid[nx][nz], dx, dz)) {
                                violations++;
                            }
                        }
                    }
                }
            }
        }
        return new Sample(total, drawn, result, moved, regionMin, regionMax, special, violations);
    }

    private static String pct(double value) {
        return String.format(Locale.ROOT, "%.2f%%", value * 100);
    }

    private static String report(String version, List<Material> pool) throws Exception {
        StringBuilder out = new StringBuilder();
        out.append("# Material frequencies, Minecraft ").append(version).append("\n\n");
        Map<Category, Long> sizes = new EnumMap<>(Category.class);
        pool.forEach(m -> sizes.merge(m.category(), 1L, Long::sum));
        out.append("Pool: ").append(pool.size()).append(" materials. Per category: ");
        sizes.forEach((c, n) -> out.append(c.key()).append(' ').append(n).append(", "));
        out.append("\n");
        for (Preset preset : new Preset[]{Preset.CLASSIC, Preset.BALANCED, Preset.EXTREME}) {
            Sample s = sample(pool, preset);
            out.append("\n## ").append(preset.key()).append(" (").append(s.total()).append(" chunk positions, ")
                    .append(SEEDS.length).append(" seeds)\n\n");
            out.append("| category | range | drawn | final | region min | region max |\n|---|---|---|---|---|---|\n");
            for (Category c : Category.values()) {
                WeightRange r = preset.ranges().get(c);
                out.append("| ").append(c.key()).append(" | ").append((int) r.min()).append("-").append((int) r.max())
                        .append(" | ").append(pct(s.drawn()[c.ordinal()] / (double) s.total()))
                        .append(" | ").append(pct(s.result()[c.ordinal()] / (double) s.total()))
                        .append(" | ").append(pct(s.regionMin()[c.ordinal()]))
                        .append(" | ").append(pct(s.regionMax()[c.ordinal()])).append(" |\n");
            }
            long movedTotal = 0;
            for (long m : s.moved()) {
                movedTotal += m;
            }
            out.append("\nHazardous candidates moved to a safe material by adjacency: ").append(movedTotal)
                    .append(" (").append(pct(movedTotal / (double) s.total())).append(" of all chunks). By drawn category: ");
            for (Category c : SPECIAL) {
                if (s.drawn()[c.ordinal()] > 0) {
                    out.append(c.key()).append(' ').append(s.moved()[c.ordinal()]).append(" of ")
                            .append(s.drawn()[c.ordinal()]).append(" (")
                            .append(pct(s.moved()[c.ordinal()] / (double) s.drawn()[c.ordinal()])).append("), ");
                }
            }
            out.append("\n\nRemaining incompatible pairs after the rules: ").append(s.adjacencyViolations()).append("\n");
            out.append("\nIndividual special materials, final share of all chunks:\n\n");
            s.special().entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .forEach(e -> out.append("- ").append(e.getKey()).append(": ")
                            .append(pct(e.getValue() / (double) s.total())).append("\n"));
        }
        return out.toString();
    }

    @Test
    void sampleBothCatalogs() throws Exception {
        boolean any = false;
        for (String version : new String[]{"1.21.11", "26.3"}) {
            List<Material> pool = catalog(version);
            if (pool == null) {
                continue;
            }
            any = true;
            String text = report(version, pool);
            Path file = Path.of("build", "frequency-report-" + version + ".md");
            Files.createDirectories(file.getParent());
            Files.writeString(file, text);

            for (Preset preset : new Preset[]{Preset.CLASSIC, Preset.BALANCED}) {
                Sample s = sample(pool, preset);
                assertTrue(s.total() >= 100_000, "sample size " + s.total());
                assertEquals(0, s.adjacencyViolations());
                double ordinary = 0;
                for (Category c : Category.values()) {
                    if (c.isPlainSolid()) {
                        ordinary += s.result()[c.ordinal()] / (double) s.total();
                    }
                }
                assertTrue(ordinary > 0.78, preset.key() + " ordinary share " + ordinary);
                assertEquals(0, s.result()[Category.GRAVITY.ordinal()], "gravity chunks are excluded by default");
                for (Category c : new Category[]{Category.TNT, Category.WATER, Category.LAVA, Category.VOID}) {
                    assertTrue(s.result()[c.ordinal()] / (double) s.total() < 0.06, c.key());
                }
            }
            assertFalse(text.isEmpty());
        }
        assumeTrue(any, "no catalog resources; run tools/catalog.py first");
    }
}
