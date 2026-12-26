package dev.randomchunk.mod;

import dev.randomchunk.core.ChunkView;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluids;

import java.util.BitSet;

/**
 * A copy of a loaded chunk's blocks that the chunk pass can rewrite in memory. Nothing reaches the world until
 * {@link LiveEdit} applies the changes, a few thousand per tick. Blocks with block entities show up as an
 * unbreakable block, so the pass never touches them.
 */
final class LiveChunkView implements ChunkView {
    private final LevelChunk chunk;
    private final BlockCatalog catalog;
    private final int minY;
    private final int height;
    private final int[] ids;
    private final BlockState[] original;
    private final BitSet touched;
    private final int shield;
    private int shielded;

    LiveChunkView(LevelChunk chunk, BlockCatalog catalog, int shield) {
        this.chunk = chunk;
        this.catalog = catalog;
        this.shield = shield;
        this.minY = ChunkCompat.minY(chunk);
        this.height = chunk.getHeight();
        this.ids = new int[height * 256];
        this.original = new BlockState[height * 256];
        this.touched = new BitSet(height * 256);
        LevelChunkSection[] sections = chunk.getSections();
        for (int s = 0; s < sections.length; s++) {
            LevelChunkSection section = sections[s];
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState state = section.getBlockState(x, y, z);
                        int index = ((s * 16 + y) << 8) | (z << 4) | x;
                        original[index] = state;
                        if (state.hasBlockEntity()) {
                            ids[index] = shield;
                            shielded++;
                        } else {
                            ids[index] = BuiltInRegistries.BLOCK.getId(state.getBlock());
                        }
                    }
                }
            }
        }
    }

    int shielded() {
        return shielded;
    }

    private int at(int x, int y, int z) {
        return ((y - minY) << 8) | (z << 4) | x;
    }

    @Override
    public int chunkX() {
        return PosCompat.x(chunk.getPos());
    }

    @Override
    public int chunkZ() {
        return PosCompat.z(chunk.getPos());
    }

    @Override
    public int minY() {
        return minY;
    }

    @Override
    public int maxY() {
        return minY + height;
    }

    @Override
    public boolean isSectionEmpty(int sectionBottomY) {
        return chunk.getSection((sectionBottomY - minY) >> 4).hasOnlyAir();
    }

    @Override
    public int get(int localX, int y, int localZ) {
        return ids[at(localX, y, localZ)];
    }

    @Override
    public int waterOf(int localX, int y, int localZ) {
        BlockState state = original[at(localX, y, localZ)];
        return state.getFluidState().getType() == Fluids.WATER && ids[at(localX, y, localZ)] != shield
                ? catalog.water() : -1;
    }

    @Override
    public void set(int localX, int y, int localZ, int block) {
        int index = at(localX, y, localZ);
        if (ids[index] == shield) {
            return;
        }
        ids[index] = block;
        touched.set(index);
    }

    @Override
    public void scheduleFluidTick(int localX, int y, int localZ, int delayTicks) {
        // Live edits never start fluid flows.
    }

    /** What the pass changed: packed positions (y offset, z, x) and the old and new states, equal ones left out. */
    Changes changes() {
        int count = 0;
        int[] positions = new int[touched.cardinality()];
        int[] before = new int[positions.length];
        int[] after = new int[positions.length];
        for (int i = touched.nextSetBit(0); i >= 0; i = touched.nextSetBit(i + 1)) {
            BlockState next = catalog.state(ids[i]);
            BlockState old = original[i];
            if (next == old) {
                continue;
            }
            positions[count] = i;
            before[count] = Block.BLOCK_STATE_REGISTRY.getId(old);
            after[count] = Block.BLOCK_STATE_REGISTRY.getId(next);
            count++;
        }
        return new Changes(java.util.Arrays.copyOf(positions, count), java.util.Arrays.copyOf(before, count),
                java.util.Arrays.copyOf(after, count));
    }

    /** Packed position is {@code (y - minY) << 8 | z << 4 | x}. */
    record Changes(int[] positions, int[] before, int[] after) {
        int size() {
            return positions.length;
        }
    }
}
