package dev.randomchunk.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Samples the real material pools of every supported Minecraft version through the same ChunkPlan that production uses:
 * no chunk is generated, only the plan is asked. Writes build/frequencies-VERSION.tsv and a summary.
 */
class FrequencyReportTest {
    private static final long[] SEEDS = {1L, 42L, 8675309L, -77L, 123456789012345L, 7L, 99L, -9_000_000_000L,
            424242L, 25630L};
    private static final int WINDOW = 200;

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

    private record Sample(long total, Map<String, Long> drawn, Map<String, Long> result, long moved,
                          long violations) {
    }

    private static Sample sample(List<Material> pool) throws Exception {
        Map<String, Long> drawn = new HashMap<>();
        Map<String, Long> result = new HashMap<>();
        long total = 0;
        long moved = 0;
        long violations = 0;
        for (long seed : SEEDS) {
            ChunkPlan plan = ChunkPlan.compile(seed, pool, Map.of(), Map.of(), Set.of(),
                    Adjacency.of(true, true, Adjacency.defaultRules()));
            Category[][] grid = new Category[2 * WINDOW][2 * WINDOW];
            for (int x = -WINDOW; x < WINDOW; x++) {
                for (int z = -WINDOW; z < WINDOW; z++) {
                    ChunkPlan.Decision d = plan.decide(x, z);
                    drawn.merge(d.drawn().id(), 1L, Long::sum);
                    result.merge(d.result().id(), 1L, Long::sum);
                    moved += d.outcome() == ChunkPlan.Outcome.MOVED_BY_ADJACENCY ? 1 : 0;
                    grid[x + WINDOW][z + WINDOW] = d.result().category();
                    total++;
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
        return new Sample(total, drawn, result, moved, violations);
    }

    private static String pct(double value) {
        return String.format(Locale.ROOT, "%.4f%%", value * 100);
    }

    @Test
    void sampleEveryCatalog() throws Exception {
        boolean any = false;
        for (String version : new String[]{"1.20.1", "1.21.1", "1.21.11", "26.3"}) {
            List<Material> pool = catalog(version);
            if (pool == null) {
                continue;
            }
            any = true;
            Sample s = sample(pool);
            assertTrue(s.total() >= 1_000_000, "sample size " + s.total());
            assertEquals(0, s.violations());

            int n = pool.size();
            double expected = s.total() / (double) n;
            double chi = 0;
            double worst = 0;
            StringBuilder tsv = new StringBuilder("material\tcategory\texpected\tdrawn\tz_drawn\tfinal\n");
            for (Material m : pool.stream().sorted(java.util.Comparator.comparing(Material::id)).toList()) {
                long drawn = s.drawn().getOrDefault(m.id(), 0L);
                long result = s.result().getOrDefault(m.id(), 0L);
                double z = (drawn - expected) / Math.sqrt(expected * (1 - 1.0 / n));
                chi += (drawn - expected) * (drawn - expected) / expected;
                worst = Math.max(worst, Math.abs(z));
                tsv.append(m.id()).append('\t').append(m.category().key()).append('\t')
                        .append(String.format(Locale.ROOT, "%.1f", expected)).append('\t').append(drawn).append('\t')
                        .append(String.format(Locale.ROOT, "%.2f", z)).append('\t').append(result).append('\n');
            }
            int df = n - 1;
            StringBuilder summary = new StringBuilder();
            summary.append("version ").append(version).append(": ").append(n).append(" materials, ")
                    .append(s.total()).append(" chunk selections over ").append(SEEDS.length).append(" seeds\n")
                    .append("expected per material ").append(pct(1.0 / n)).append("\n")
                    .append(String.format(Locale.ROOT, "chi-square %.1f for %d degrees of freedom (z %.2f)%n", chi, df,
                            (chi - df) / Math.sqrt(2.0 * df)))
                    .append(String.format(Locale.ROOT, "largest single-material deviation %.2f standard deviations%n",
                            worst))
                    .append("moved by adjacency ").append(s.moved()).append(" (").append(pct(s.moved() / (double) s.total()))
                    .append(")\n");
            for (String id : new String[]{"minecraft:tnt", "minecraft:water", "minecraft:lava", "minecraft:air",
                    "minecraft:diamond_block", "minecraft:ancient_debris", "minecraft:stone", "minecraft:oak_planks"}) {
                summary.append(String.format(Locale.ROOT, "%-28s drawn %s final %s%n", id,
                        pct(s.drawn().getOrDefault(id, 0L) / (double) s.total()),
                        pct(s.result().getOrDefault(id, 0L) / (double) s.total())));
            }
            Path dir = Path.of("build");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("frequencies-" + version + ".tsv"), tsv.toString());
            Files.writeString(dir.resolve("frequency-summary-" + version + ".txt"), summary.toString());

            assertTrue(Math.abs(chi - df) < 6 * Math.sqrt(2.0 * df), "chi-square " + chi + " for " + df);
            assertTrue(worst < 5.5, "worst deviation " + worst);
            for (String id : new String[]{"minecraft:tnt", "minecraft:water", "minecraft:lava", "minecraft:air"}) {
                assertTrue(s.result().getOrDefault(id, 0L) / (double) s.total() <= 1.05 / n,
                        id + " must not be more common than any other material");
            }
        }
        assumeTrue(any, "no catalog resources; run tools/catalog.py first");
    }
}
