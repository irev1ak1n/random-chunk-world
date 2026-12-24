package dev.randomchunk.mod.mixin;

import dev.randomchunk.mod.MarkHolder;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ChunkAccess.class)
public abstract class ChunkAccessMarkMixin implements MarkHolder {
    @Unique
    private volatile String randomchunk$mark;

    @Override
    public String randomchunk$getMark() {
        return randomchunk$mark;
    }

    @Override
    public void randomchunk$setMark(String mark) {
        randomchunk$mark = mark;
    }
}
