package dev.randomchunk.mod.mixin;

import net.minecraft.world.ticks.ProtoChunkTicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Set;

/** Lets the chunk pass drop fluid ticks that vanilla queued before the pass ran. */
@Mixin(ProtoChunkTicks.class)
public interface ProtoChunkTicksMixin {
    @Accessor("ticks")
    List<?> randomchunk$ticks();

    @Accessor("ticksPerPosition")
    Set<?> randomchunk$ticksPerPosition();
}
