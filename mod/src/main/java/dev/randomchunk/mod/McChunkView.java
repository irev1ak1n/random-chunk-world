package dev.randomchunk.mod;

import dev.randomchunk.core.ChunkView;
import dev.randomchunk.mod.mixin.ProtoChunkTicksMixin;
import it.unimi.dsi.fastutil.shorts.ShortList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.ticks.ScheduledTick;

import java.util.BitSet;

// Writes go straight to sections, skipping neighbour updates, callbacks, physics and fluid ticks.
final class McChunkView implements ChunkView, AutoCloseable {
    private final ProtoChunk chunk;
    private final BlockCatalog catalog;
    private final long gameTime;
    private final LevelChunkSection[] sections;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    // A registry lookup per position was the largest cost of the pass in the previous project.
    private final Block[] cachedBlocks = new Block[256];
    private final int[] cachedIds = new int[256];
    // Null for sections without queued shape updates.
    private final BitSet[] replaced;
    private long tickOrder;
    private boolean quietFluids;

    McChunkView(ProtoChunk chunk, BlockCatalog catalog, long gameTime) {
        this.chunk = chunk;
        this.catalog = catalog;
        this.gameTime = gameTime;
        this.sections = chunk.getSections();
        this.replaced = new BitSet[sections.length];
        for (LevelChunkSection section : sections) {
            section.acquire();
        }
    }

    /** Vanilla marks fluid blocks to flow when the chunk goes live; this cancels that for the pass. */
    void quietFluids() {
        quietFluids = true;
        // Fluid ticks queued by vanilla features would start flows the mode is meant to prevent.
        if (chunk.getFluidTicks() instanceof ProtoChunkTicksMixin queued) {
            queued.randomchunk$ticks().clear();
            queued.randomchunk$ticksPerPosition().clear();
        }
    }

    @Override
    public void close() {
        dropQueuedUpdates();
        for (LevelChunkSection section : sections) {
            section.release();
        }
    }

    // A queued shape update must not run against a new block.
    private void dropQueuedUpdates() {
        ShortList[] postProcessing = chunk.getPostProcessing();
        for (int i = 0; i < replaced.length; i++) {
            BitSet positions = replaced[i];
            if (positions != null) {
                postProcessing[i].removeIf((short packed) -> positions.get(packed));
            }
            ShortList pending = postProcessing[i];
            if (quietFluids && pending != null && !pending.isEmpty()) {
                LevelChunkSection section = sections[i];
                // Same packing as ProtoChunk.packOffsetCoordinates.
                pending.removeIf((short packed) -> section.getBlockState(packed & 15, packed >> 4 & 15,
                        packed >> 8 & 15).getBlock() instanceof LiquidBlock);
            }
        }
    }

    private LevelChunkSection section(int y) {
        return sections[SectionPos.blockToSectionCoord(y) - ChunkCompat.minSectionY(chunk)];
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
        return ChunkCompat.minY(chunk);
    }

    @Override
    public int maxY() {
        return ChunkCompat.minY(chunk) + chunk.getHeight();
    }

    @Override
    public boolean isSectionEmpty(int sectionBottomY) {
        return section(sectionBottomY).hasOnlyAir();
    }

    @Override
    public int get(int localX, int y, int localZ) {
        Block block = section(y).getBlockState(localX, y & 15, localZ).getBlock();
        int slot = System.identityHashCode(block) & 255;
        if (cachedBlocks[slot] != block) {
            cachedBlocks[slot] = block;
            cachedIds[slot] = BuiltInRegistries.BLOCK.getId(block);
        }
        return cachedIds[slot];
    }

    @Override
    public int waterOf(int localX, int y, int localZ) {
        BlockState state = section(y).getBlockState(localX, y & 15, localZ);
        return state.getFluidState().getType() == Fluids.WATER ? catalog.water() : -1;
    }

    @Override
    public void set(int localX, int y, int localZ, int block) {
        BlockState state = catalog.state(block);
        BlockState previous = section(y).setBlockState(localX, y & 15, localZ, state, false);

        int index = SectionPos.blockToSectionCoord(y) - ChunkCompat.minSectionY(chunk);
        ShortList pending = chunk.getPostProcessing()[index];
        if (pending != null && !pending.isEmpty()) {
            if (replaced[index] == null) {
                replaced[index] = new BitSet(4096);
            }
            // Same packing as ProtoChunk.packOffsetCoordinates.
            replaced[index].set(localX | (y & 15) << 4 | localZ << 8);
        }
        if (previous.hasBlockEntity()) {
            cursor.set((chunkX() << 4) + localX, y, (chunkZ() << 4) + localZ);
            chunk.removeBlockEntity(cursor);
        }
    }

    @Override
    public void scheduleFluidTick(int localX, int y, int localZ, int delayTicks) {
        cursor.set((chunkX() << 4) + localX, y, (chunkZ() << 4) + localZ);
        Fluid fluid = section(y).getBlockState(localX, y & 15, localZ).getFluidState().getType();
        chunk.getFluidTicks().schedule(new ScheduledTick<>(fluid, cursor.immutable(), gameTime + delayTicks,
                tickOrder++));
    }

    ProtoChunk chunk() {
        return chunk;
    }
}
