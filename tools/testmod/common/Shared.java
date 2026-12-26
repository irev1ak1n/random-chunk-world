package rcwtest;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class Shared {
    private Shared() {
    }

    /** Name and block: some should join the pool, some must be filtered out. */
    static Block plain(BlockBehaviour.Properties p) {
        return new Block(p.strength(1.5f));
    }

    static Block glowing(BlockBehaviour.Properties p) {
        return new Block(p.strength(1.5f).lightLevel(s -> 15));
    }

    static Block ticking(BlockBehaviour.Properties p) {
        return new Block(p.strength(1.5f).randomTicks());
    }

    static Block slab(BlockBehaviour.Properties p) {
        return new SlabBlock(p.strength(1.5f));
    }
}
