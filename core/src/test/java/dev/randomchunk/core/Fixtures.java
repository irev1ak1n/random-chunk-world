package dev.randomchunk.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Fixtures {
    static final int AIR = 0;
    static final int STONE = 1;
    static final int DIRT = 2;
    static final int WATER = 3;
    static final int LAVA = 4;
    static final int TNT = 5;
    static final int BEDROCK = 6;
    static final int FRAME = 7;
    static final int CHEST = 8;
    static final int DIAMOND = 9;
    static final int OAK = 10;
    static final int SAND = 11;
    static final int GRASS = 12;
    static final int STAIRS = 13;

    static final byte[] KINDS = {
            BlockKind.AIR, BlockKind.REPLACE, BlockKind.REPLACE, BlockKind.FLUID, BlockKind.LAVA,
            BlockKind.REPLACE, BlockKind.BEDROCK, BlockKind.KEEP, BlockKind.CONTAINER, BlockKind.REPLACE,
            BlockKind.REPLACE, BlockKind.REPLACE, BlockKind.PLANT, BlockKind.SHAPED};

    private Fixtures() {
    }

    static List<Material> pool() {
        return List.of(new Material("minecraft:stone", Category.COMMON, STONE),
                new Material("minecraft:dirt", Category.COMMON, DIRT),
                new Material("minecraft:oak_log", Category.DECORATIVE, OAK),
                new Material("minecraft:diamond_block", Category.VALUABLE, DIAMOND),
                new Material("minecraft:water", Category.WATER, WATER),
                new Material("minecraft:lava", Category.LAVA, LAVA),
                new Material("minecraft:air", Category.VOID, AIR),
                new Material("minecraft:tnt", Category.TNT, TNT));
    }

    /** One or more materials of every category, in the shape of the real registry. */
    static List<Material> widePool() {
        List<Material> all = new ArrayList<>(pool());
        String[][] extra = {
                {"andesite", "granite", "tuff", "calcite", "netherrack", "end_stone", "clay", "podzol"},
                {"cobblestone", "stone_bricks", "bricks", "polished_andesite", "smooth_stone", "white_concrete"},
                {"birch_planks", "white_wool", "glass", "dark_oak_log", "red_wool", "purpur_pillar"},
                {"iron_block", "gold_ore", "coal_ore", "emerald_block"},
                {"crafting_table", "bookshelf", "hay_block"},
                {"gravel", "red_sand"},
                {"magma_block"},
                {"infested_stone", "infested_deepslate"}};
        Category[] categories = {Category.COMMON, Category.BUILDING, Category.DECORATIVE, Category.VALUABLE,
                Category.FUNCTIONAL, Category.HAZARDOUS, Category.INFESTED};
        int index = 100;
        for (int c = 0; c < categories.length; c++) {
            for (String name : extra[c]) {
                all.add(new Material("minecraft:" + name, categories[c], index++));
            }
        }
        return all;
    }

    static ChunkPlan plan(long seed) throws ChunkPlan.EmptyPoolException {
        return ChunkPlan.compile(seed, widePool(), Map.of(), Map.of(), Set.of(),
                Adjacency.of(true, true, Adjacency.defaultRules()));
    }

    /** A column-based hill with a cave, frames and a chest, filled bottom-up in a 384 high chunk. */
    static final class Grid implements ChunkView {
        final int cx;
        final int cz;
        final int[] blocks = new int[16 * 16 * 384];
        final List<int[]> ticks = new ArrayList<>();
        final java.util.Set<Integer> waterlogged = new java.util.HashSet<>();

        Grid(int cx, int cz) {
            this.cx = cx;
            this.cz = cz;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int height = 40 + x + z;
                    for (int y = 0; y < height; y++) {
                        blocks[index(x, y - 64, z)] = y == 0 ? BEDROCK : y == height - 1 ? DIRT : STONE;
                    }
                }
            }
            blocks[index(1, 42 - 64, 1)] = GRASS;
            blocks[index(2, 43 - 64, 1)] = STAIRS;
            // A cave and one frame and chest.
            for (int y = 20; y < 24; y++) {
                for (int x = 4; x < 8; x++) {
                    blocks[index(x, y - 64, 5)] = AIR;
                }
            }
            blocks[index(9, 30 - 64, 9)] = FRAME;
            blocks[index(10, 30 - 64, 9)] = CHEST;
        }

        int index(int x, int y, int z) {
            return ((y + 64) * 16 + z) * 16 + x;
        }

        @Override
        public int chunkX() {
            return cx;
        }

        @Override
        public int chunkZ() {
            return cz;
        }

        @Override
        public int minY() {
            return -64;
        }

        @Override
        public int maxY() {
            return 320;
        }

        @Override
        public boolean isSectionEmpty(int sectionBottomY) {
            return false;
        }

        @Override
        public int get(int x, int y, int z) {
            return blocks[index(x, y, z)];
        }

        @Override
        public void set(int x, int y, int z, int block) {
            blocks[index(x, y, z)] = block;
        }

        @Override
        public int waterOf(int x, int y, int z) {
            return waterlogged.contains(index(x, y, z)) ? WATER : -1;
        }

        @Override
        public void scheduleFluidTick(int x, int y, int z, int delay) {
            ticks.add(new int[]{x, y, z, delay});
        }
    }

    static ChunkPass.Job job(Material material, boolean voidBedrock, int budget) {
        return new ChunkPass.Job(material.index(), DIAMOND, material.category(), KINDS, true, true, voidBedrock, true,
                AIR, budget, new int[]{STONE, STONE, STONE, STONE}, List.of(), List.of(), Vegetation.REPLACE);
    }
}
