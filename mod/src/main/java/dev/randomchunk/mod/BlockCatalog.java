package dev.randomchunk.mod;

import dev.randomchunk.core.BlockKind;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CoralBlock;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** A snapshot of the block registry: what each block is for the chunk pass, and what may fill a chunk. */
public final class BlockCatalog {
    // Blocks the game needs as generated; matched by name so absent blocks do no harm.
    private static final Set<String> KEEP = Set.of(
            "end_portal_frame", "end_portal", "nether_portal", "end_gateway", "spawner", "trial_spawner", "vault",
            "barrier", "light", "structure_void", "structure_block", "jigsaw", "command_block",
            "chain_command_block", "repeating_command_block", "moving_piston", "piston_head", "test_block",
            "test_instance_block", "reinforced_deepslate");

    private static final Set<String> CONTAINERS = Set.of(
            "chest", "trapped_chest", "barrel", "ender_chest", "decorated_pot", "suspicious_sand",
            "suspicious_gravel");

    // Full-looking terrain whose collision box is not a full cube.
    private static final Set<String> EXTRA = Set.of(
            "slime_block", "honey_block", "mud", "soul_sand", "powder_snow", "cobweb");

    private static final Set<String> COMMON = Set.of(
            "stone", "deepslate", "dirt", "grass_block", "coarse_dirt", "rooted_dirt", "podzol", "mycelium",
            "netherrack", "end_stone", "andesite", "diorite", "granite", "tuff", "calcite", "basalt",
            "smooth_basalt", "blackstone", "clay", "snow_block", "sandstone", "red_sandstone", "terracotta",
            "moss_block", "dripstone_block", "soul_soil", "crimson_nylium", "warped_nylium", "mud");

    private static final Set<String> RESOURCE = Set.of(
            "cobblestone", "iron_block", "coal_block", "raw_iron_block", "iron_ore", "deepslate_iron_ore",
            "coal_ore", "deepslate_coal_ore", "copper_ore", "deepslate_copper_ore", "crafting_table",
            "hay_block", "bookshelf");

    private static final Pattern VALUABLE = Pattern.compile(
            "(diamond|emerald|gold|lapis|redstone_ore|redstone_block|netherite|ancient_debris|quartz_ore)");

    private static final Set<String> HAZARDOUS = Set.of("magma_block", "powder_snow", "cobweb");

    private final List<Material> candidates;
    private final String[] ids;
    private final byte[] kinds;
    private final BlockState[] states;
    private final int air;
    private final int water;
    private final int lava;
    private final java.util.Map<String, Integer> byId;

    private BlockCatalog(List<Material> candidates, String[] ids, byte[] kinds, BlockState[] states, int air,
                         int water, int lava, java.util.Map<String, Integer> byId) {
        this.candidates = List.copyOf(candidates);
        this.ids = ids;
        this.kinds = kinds;
        this.states = states;
        this.air = air;
        this.water = water;
        this.lava = lava;
        this.byId = byId;
    }

    public static BlockCatalog snapshot(FeatureFlagSet features) {
        int size = BuiltInRegistries.BLOCK.size();
        String[] ids = new String[size];
        byte[] kinds = new byte[size];
        BlockState[] states = new BlockState[size];
        List<Material> candidates = new ArrayList<>();
        java.util.Map<String, Integer> byId = new java.util.HashMap<>();

        for (int index = 0; index < size; index++) {
            Block block = BuiltInRegistries.BLOCK.byId(index);
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            String name = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : "";
            BlockState state = safeState(block);
            ids[index] = id;
            states[index] = state;
            byId.put(id, index);
            kinds[index] = kindOf(block, state, name);

            Category category = categoryOf(block, state, id, name, features);
            if (category != null) {
                candidates.add(new Material(id, category, index));
            }
        }
        return new BlockCatalog(candidates, ids, kinds, states,
                byId.get("minecraft:air"), byId.get("minecraft:water"), byId.get("minecraft:lava"), byId);
    }

    private static BlockState safeState(Block block) {
        BlockState state = block.defaultBlockState();
        // Generated leaves with no trunk would otherwise decay.
        if (state.hasProperty(BlockStateProperties.PERSISTENT)) {
            state = state.setValue(BlockStateProperties.PERSISTENT, true);
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        return state;
    }

    private static byte kindOf(Block block, BlockState state, String name) {
        if (state.isAir()) {
            return BlockKind.AIR;
        }
        if (block instanceof LiquidBlock || block == Blocks.BUBBLE_COLUMN) {
            return BlockKind.FLUID;
        }
        if (name.equals("bedrock")) {
            return BlockKind.BEDROCK;
        }
        if (KEEP.contains(name) || block.defaultDestroyTime() < 0) {
            return BlockKind.KEEP;
        }
        if (CONTAINERS.contains(name) || name.endsWith("shulker_box")) {
            return BlockKind.CONTAINER;
        }
        return BlockKind.REPLACE;
    }

    /** Null if the block can never fill a chunk. */
    private static Category categoryOf(Block block, BlockState state, String id, String name,
                                       FeatureFlagSet features) {
        switch (name) {
            case "water":
                return Category.WATER;
            case "lava":
                return Category.LAVA;
            case "air":
                return Category.VOID;
            case "tnt":
                return Category.TNT;
            default:
                break;
        }
        if (!block.isEnabled(features) || state.isAir() || block instanceof LiquidBlock) {
            return null;
        }
        boolean extra = EXTRA.contains(name);
        boolean fullCube = state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if (!fullCube && !extra) {
            return null;
        }
        if (state.hasBlockEntity() || block.defaultDestroyTime() < 0 || KEEP.contains(name)
                || state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                || state.hasProperty(BlockStateProperties.BED_PART)
                || block.getStateDefinition().getPossibleStates().stream().anyMatch(PoiTypes::hasPoi)) {
            return null;
        }
        // Chorus pops off without support and live coral dies without water.
        if (name.startsWith("chorus_") || block instanceof CoralBlock) {
            return null;
        }
        boolean plant = Plants.isPlant(block) && !(block instanceof LeavesBlock);
        boolean power = state.isSignalSource() || block instanceof PistonBaseBlock
                || block instanceof RedstoneLampBlock || block instanceof NoteBlock;
        if (plant || (power && !name.equals("redstone_block"))) {
            return null;
        }
        if (block instanceof Fallable) {
            return Category.GRAVITY;
        }
        if (HAZARDOUS.contains(name) || block instanceof InfestedBlock) {
            return Category.HAZARDOUS;
        }
        if (VALUABLE.matcher(name).find()) {
            return Category.VALUABLE;
        }
        boolean wood = BuiltInRegistries.BLOCK.wrapAsHolder(block).tags()
                .map(tag -> tag.location().toString())
                .collect(Collectors.toSet()).stream()
                .anyMatch(t -> t.equals("minecraft:logs") || t.equals("minecraft:planks"));
        if (wood || RESOURCE.contains(name)) {
            return Category.RESOURCE;
        }
        if (COMMON.contains(name) || name.endsWith("_terracotta") && !name.contains("glazed")) {
            return Category.COMMON;
        }
        return Category.DECORATIVE;
    }

    public List<Material> candidates() {
        return candidates;
    }

    public byte[] kinds() {
        return kinds;
    }

    public int air() {
        return air;
    }

    public int water() {
        return water;
    }

    public int lava() {
        return lava;
    }

    public int index(String id) {
        return byId.getOrDefault(id, -1);
    }

    public String id(int index) {
        return ids[index];
    }

    public BlockState state(int index) {
        return states[index];
    }

    public boolean isTagged(int index, String tag) {
        Block block = BuiltInRegistries.BLOCK.byId(index);
        return BuiltInRegistries.BLOCK.wrapAsHolder(block).tags()
                .anyMatch(t -> t.location().toString().equals(tag));
    }
}
