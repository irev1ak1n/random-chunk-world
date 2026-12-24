package dev.randomchunk.mod.mixin;

import dev.randomchunk.mod.MarkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A finished chunk keeps the mark of the generating chunk it was made from. */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMarkMixin {
    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ProtoChunk;Lnet/minecraft/world/level/chunk/LevelChunk$PostLoadProcessor;)V",
            at = @At("RETURN"))
    private void randomchunkworld$keepMark(ServerLevel level, ProtoChunk proto, LevelChunk.PostLoadProcessor processor,
                                           CallbackInfo info) {
        ((MarkHolder) this).randomchunk$setMark(((MarkHolder) proto).randomchunk$getMark());
    }
}
