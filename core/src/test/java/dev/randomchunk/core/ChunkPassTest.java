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
        List<ChunkPass.Zone> zones = List.of(new ChunkPass.Zone(room, ChunkPass.ZoneMode.ROOM));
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
    void endTowerSurvivesAnyChunkWholly() {
        Pillar pillar = new Pillar(8, 8, 3, 70 - 64);
        ChunkPass.Job job = new ChunkPass.Job(Fixtures.AIR, Fixtures.DIAMOND, Category.VOID, Fixtures.KINDS, true, true,
                true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, List.of(), List.of(pillar), Vegetation.REPLACE);
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        ChunkPass.run(job, grid);
        assertEquals(Fixtures.STONE, grid.get(8, 20 - 64, 8));
        // The rim and the top layer of the tower stay too.
        assertEquals(Fixtures.STONE, grid.get(8 + 3, 20 - 64, 8));
        assertEquals(Fixtures.STONE, grid.get(8, 69 - 64 - 28, 8));
    }

    @Test
    void naturalWaterAndLavaSurviveInOrdinaryChunks() {
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        grid.set(3, 20 - 64, 3, Fixtures.WATER);
        grid.set(4, 20 - 64, 3, Fixtures.LAVA);
        ChunkPass.run(Fixtures.job(material("minecraft:diamond_block"), true, 0), grid);
        assertEquals(Fixtures.WATER, grid.get(3, 20 - 64, 3));
        assertEquals(Fixtures.LAVA, grid.get(4, 20 - 64, 3));

        Fixtures.Grid replaced = new Fixtures.Grid(0, 0);
        replaced.set(3, 20 - 64, 3, Fixtures.WATER);
        ChunkPass.Job off = new ChunkPass.Job(Fixtures.DIAMOND, Fixtures.DIAMOND, Category.VALUABLE, Fixtures.KINDS,
                false, false, true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, List.of(), List.of(),
                Vegetation.REPLACE);
        ChunkPass.run(off, replaced);
        assertEquals(Fixtures.DIAMOND, replaced.get(3, 20 - 64, 3));
    }

    @Test
    void specialChunksKeepNaturalWaterAndLava() {
        Fixtures.Grid water = new Fixtures.Grid(0, 0);
        water.set(4, 20 - 64, 3, Fixtures.LAVA);
        ChunkPass.run(Fixtures.job(material("minecraft:water"), true, 0), water);
        assertEquals(Fixtures.LAVA, water.get(4, 20 - 64, 3));

        Fixtures.Grid lava = new Fixtures.Grid(0, 0);
        lava.set(3, 20 - 64, 3, Fixtures.WATER);
        ChunkPass.run(Fixtures.job(material("minecraft:lava"), true, 0), lava);
        assertEquals(Fixtures.WATER, lava.get(3, 20 - 64, 3));

        Fixtures.Grid hole = new Fixtures.Grid(0, 0);
        hole.set(3, 20 - 64, 3, Fixtures.WATER);
        hole.set(4, 20 - 64, 3, Fixtures.LAVA);
        ChunkPass.run(Fixtures.job(material("minecraft:air"), true, 0), hole);
        assertEquals(Fixtures.WATER, hole.get(3, 20 - 64, 3));
        assertEquals(Fixtures.LAVA, hole.get(4, 20 - 64, 3));
        assertEquals(Fixtures.AIR, hole.get(8, 10 - 64, 8));
    }

    @Test
    void containsFindsNaturalLava() {
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        assertFalse(ChunkPass.contains(grid, Fixtures.KINDS, BlockKind.LAVA));
        grid.set(9, 12 - 64, 2, Fixtures.LAVA);
        assertTrue(ChunkPass.contains(grid, Fixtures.KINDS, BlockKind.LAVA));
    }

    @Test
    void vegetationModesTreatPlantsAsAsked() {
        for (Vegetation mode : Vegetation.values()) {
            Fixtures.Grid grid = new Fixtures.Grid(0, 0);
            ChunkPass.Job job = new ChunkPass.Job(Fixtures.DIAMOND, Fixtures.DIAMOND, Category.VALUABLE,
                    Fixtures.KINDS, true, true, true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, List.of(),
                    List.of(), mode);
            ChunkPass.run(job, grid);
            int expected = switch (mode) {
                case REPLACE -> Fixtures.DIAMOND;
                case KEEP -> Fixtures.GRASS;
                case REMOVE -> Fixtures.AIR;
            };
            assertEquals(expected, grid.get(1, 42 - 64, 1), mode.key());
        }
    }

    @Test
    void waterloggedPlantsKeepTheirWater() {
        for (boolean preserve : new boolean[]{true, false}) {
            Fixtures.Grid grid = new Fixtures.Grid(0, 0);
            grid.waterlogged.add(grid.index(1, 42 - 64, 1));
            ChunkPass.Job job = new ChunkPass.Job(Fixtures.DIAMOND, Fixtures.DIAMOND, Category.VALUABLE,
                    Fixtures.KINDS, preserve, true, true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, List.of(),
                    List.of(), Vegetation.REPLACE);
            ChunkPass.run(job, grid);
            assertEquals(preserve ? Fixtures.WATER : Fixtures.DIAMOND, grid.get(1, 42 - 64, 1));
        }
    }

    @Test
    void functionalZonesKeepShapedBlocksAndGiveUnsafeChunksASafeSolid() {
        Box house = new Box(0, 30 - 64, 0, 15, 60 - 64, 15);
        List<ChunkPass.Zone> zones = List.of(new ChunkPass.Zone(house, ChunkPass.ZoneMode.FUNCTIONAL));
        // A TNT chunk: stairs and plants stay, full blocks inside the house become the safe solid.
        ChunkPass.Job tnt = new ChunkPass.Job(Fixtures.TNT, Fixtures.OAK, Category.TNT, Fixtures.KINDS, true, true,
                true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, zones, List.of(), Vegetation.REPLACE);
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        ChunkPass.run(tnt, grid);
        assertEquals(Fixtures.STAIRS, grid.get(2, 43 - 64, 1));
        assertEquals(Fixtures.GRASS, grid.get(1, 42 - 64, 1));
        assertEquals(Fixtures.OAK, grid.get(5, 35 - 64, 5));
        // Outside the box the chunk is TNT as usual.
        assertEquals(Fixtures.TNT, grid.get(5, 10 - 64, 5));

        // A plain solid chunk keeps its own material inside the box.
        ChunkPass.Job solid = new ChunkPass.Job(Fixtures.DIAMOND, Fixtures.OAK, Category.VALUABLE, Fixtures.KINDS,
                true, true, true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, zones, List.of(), Vegetation.REPLACE);
        Fixtures.Grid plain = new Fixtures.Grid(0, 0);
        ChunkPass.Result result = ChunkPass.run(solid, plain);
        assertEquals(Fixtures.DIAMOND, plain.get(5, 35 - 64, 5));
        assertTrue(result.protectedBlocks() >= 1);
    }

    @Test
    void leavesChunksGiveStructureWallsASolidThatHoldsThingsUp() {
        Box house = new Box(0, 30 - 64, 0, 15, 60 - 64, 15);
        List<ChunkPass.Zone> zones = List.of(new ChunkPass.Zone(house, ChunkPass.ZoneMode.FUNCTIONAL));
        ChunkPass.Job leaves = new ChunkPass.Job(Fixtures.DIAMOND, Fixtures.OAK, Category.DECORATIVE, Fixtures.KINDS,
                true, true, true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, zones, List.of(), Vegetation.REPLACE,
                true);
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        ChunkPass.run(leaves, grid);
        assertEquals(Fixtures.OAK, grid.get(5, 35 - 64, 5));
        assertEquals(Fixtures.DIAMOND, grid.get(5, 10 - 64, 5));
    }

    @Test
    void shapedBlocksOneAboveAFunctionalBoxStay() {
        Box low = new Box(0, 30 - 64, 0, 15, 42 - 64, 15);
        List<ChunkPass.Zone> zones = List.of(new ChunkPass.Zone(low, ChunkPass.ZoneMode.FUNCTIONAL));
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        // The stairs sit at y 43, one above the box top at 42.
        ChunkPass.run(withZones(new Material("minecraft:diamond_block", Category.VALUABLE, Fixtures.DIAMOND), zones), grid);
        assertEquals(Fixtures.STAIRS, grid.get(2, 43 - 64, 1));
    }

    @Test
    void vanillaZonesLeaveTheirBlocksUntouched() {
        Box house = new Box(0, 30 - 64, 0, 15, 60 - 64, 15);
        List<ChunkPass.Zone> zones = List.of(new ChunkPass.Zone(house, ChunkPass.ZoneMode.VANILLA));
        ChunkPass.Job job = new ChunkPass.Job(Fixtures.DIAMOND, Fixtures.OAK, Category.VALUABLE, Fixtures.KINDS,
                true, true, true, true, Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, zones, List.of(), Vegetation.REPLACE);
        Fixtures.Grid grid = new Fixtures.Grid(0, 0);
        ChunkPass.run(job, grid);
        assertEquals(Fixtures.STONE, grid.get(5, 35 - 64, 5));
        assertEquals(Fixtures.DIAMOND, grid.get(5, 10 - 64, 5));
    }

    private static ChunkPass.Job withZones(Material m, List<ChunkPass.Zone> zones) {
        return new ChunkPass.Job(m.index(), Fixtures.DIAMOND, m.category(), Fixtures.KINDS, true, true, true, true,
                Fixtures.AIR, 0, new int[]{1, 1, 1, 1}, zones, List.of(), Vegetation.REPLACE);
    }

    private static Set<Integer> distinct(Fixtures.Grid grid) {
        Set<Integer> used = new HashSet<>();
        for (int block : grid.blocks) {
            used.add(block);
        }
        return used;
    }
}
