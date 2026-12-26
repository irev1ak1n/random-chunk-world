package rcwtest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class TestBlocks implements ModInitializer {
    @Override
    public void onInitialize() {
        add("plain_block", Shared.plain(BlockBehaviour.Properties.of()));
        add("glow_block", Shared.glowing(BlockBehaviour.Properties.of()));
        add("ticking_block", Shared.ticking(BlockBehaviour.Properties.of()));
        add("slab_block", Shared.slab(BlockBehaviour.Properties.of()));
    }

    private static void add(String name, net.minecraft.world.level.block.Block block) {
        Registry.register(BuiltInRegistries.BLOCK, Ids.of(name), block);
    }
}
