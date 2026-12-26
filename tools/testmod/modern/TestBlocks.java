package rcwtest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public final class TestBlocks implements ModInitializer {
    @Override
    public void onInitialize() {
        add("plain_block", Shared::plain);
        add("glow_block", Shared::glowing);
        add("ticking_block", Shared::ticking);
        add("slab_block", Shared::slab);
    }

    private static void add(String name, Function<BlockBehaviour.Properties, Block> make) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Ids.of(name));
        Registry.register(BuiltInRegistries.BLOCK, key, make.apply(BlockBehaviour.Properties.of().setId(key)));
    }
}
