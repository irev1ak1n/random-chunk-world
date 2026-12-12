package dev.randomchunk.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkPassTest {
    private static Material material(String id) {
        return Fixtures.pool().stream().filter(m -> m.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void solidChunkHasOneMaterialAndKeepsGeometry() {
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        int[] before = grid.blocks.clone();
        Material diamond = material("minecraft:diamond_block");
        ChunkPass.run(Fixtures.job(diamond, true, 0), grid);

        Set<Integer> used = new HashSet<>();
        for (int i = 0; i < before.length; i++) {
            byte kind = Fixtures.KINDS[before[i]];
            if (kind == BlockKind.AIR) {
                assertEquals(Fixtures.AIR, grid.blocks[i], "air must stay air");
            } else if (kind == BlockKind.REPLACE) {
                assertEquals(Fixtures.DIAMOND, grid.blocks[i]);
            }
            used.add(grid.blocks[i]);
        }
        // Air, the chunk's material, and the kept bedrock, frame and chest.
        assertEquals(Set.of(Fixtures.AIR, Fixtures.DIAMOND, Fixtures.BEDROCK, Fixtures.FRAME, Fixtures.CHEST), used);
    }

    @Test
    void voidChunkRemovesTerrainAndBedrockOnlyWhenAsked() {
        Fixtures.Grid removing = new Fixtures.Grid(0, 0);
        ChunkPass.run(Fixtures.job(material("minecraft:air"), true, 0), removing);
        assertEquals(Set.of(Fixtures.AIR, Fixtures.FRAME, Fixtures.CHEST), distinct(removing));

        Fixtures.Grid keeping = new Fixtures.Grid(0, 0);
        ChunkPass.run(Fixtures.job(material("minecraft:air"), false, 0), keeping);
        assertTrue(distinct(keeping).contains(Fixtures.BEDROCK));
        assertFalse(distinct(keeping).contains(Fixtures.STONE));
    }

    @Test
    void fluidChunksScheduleBoundedTicksOnTheirSurface() {
        Fixtures.Grid grid = new Fixtures.Grid(2, -3);
        ChunkPass.Result result = ChunkPass.run(Fixtures.job(material("minecraft:water"), true, 300), grid);
        assertEquals(300, result.fluidTicks());
        assertEquals(300, grid.ticks.size());
        for (int[] tick : grid.ticks) {
            assertEquals(Fixtures.WATER, grid.get(tick[0], tick[1], tick[2]));
        }
        // Highest surfaces are chosen first.
        int top = grid.ticks.stream().mapToInt(t -> t[1]).max().orElseThrow();
        assertTrue(top >= 40 + 30 - 64 - 1);

        Fixtures.Grid contained = new Fixtures.Grid(2, -3);
        assertEquals(0, ChunkPass.run(Fixtures.job(material("minecraft:water"), true, 0), contained).fluidTicks());
    }

    @Test
    void zonesProtectSupportOnlyWhereTheChunkCannotProvideIt() {
        Box room = new Box(0, -64 + 25, 0, 15, -64 + 35, 15);
        List<ChunkPass.Zone> zones = List.of(new ChunkPass.Zone(room, false));
        ChunkPass.Job solid = withZones(material("minecraft:diamond_block"), zones);
        Fixtures.Grid a = new Fixtures.Grid(0, 0);
        ChunkPass.run(solid, a);
        assertEquals(Fixtures.DIAMOND, a.get(1, 30 - 64, 1));

        ChunkPass.Job air = withZones(material("minecraft:air"), zones);
        Fixtures.Grid b = new Fixtures.Grid(0, 0);
        ChunkPass.run(air, b);
        assertEquals(Fixtures.STONE, b.get(1, 30 - 64, 1));
        assertEquals(Fixtures.AIR, b.get(1, 10 - 64, 1));
    }

    @Test
    void endTowerCoreSurvivesAnyChunk() {
        Pillar pillar = new Pillar(8, 8, 3, 70 - 64);
        ChunkPass.Job job = new ChunkPass.Job(Fixtures.AIR, Category.VOID, Fixtures.KINDS, true, true, true,
                Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, List.of(), List.of(pillar), -1);
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        ChunkPass.run(job, grid);
        assertEquals(Fixtures.STONE, grid.get(8, 20 - 64, 8));
    }

    private static ChunkPass.Job withZones(Material m, List<ChunkPass.Zone> zones) {
        return new ChunkPass.Job(m.index(), m.category(), Fixtures.KINDS, true, true, true, Fixtures.AIR, 0,
                new int[]{1, 1, 1, 1}, zones, List.of(), -1);
    }

    private static Set<Integer> distinct(Fixtures.Grid grid) {
        Set<Integer> used = new HashSet<>();
        for (int block : grid.blocks) {
            used.add(block);
        }
        return used;
    }
}
