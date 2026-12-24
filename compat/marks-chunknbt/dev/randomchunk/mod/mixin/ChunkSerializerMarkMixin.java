package dev.randomchunk.mod.mixin;

import dev.randomchunk.mod.MarkHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkSerializer.class)
public abstract class ChunkSerializerMarkMixin {
    private static final String TAG = "randomchunkworld_processed";

    @Inject(method = "write", at = @At("RETURN"))
    private static void randomchunkworld$save(ServerLevel level, ChunkAccess chunk,
                                              CallbackInfoReturnable<CompoundTag> info) {
        String mark = ((MarkHolder) chunk).randomchunk$getMark();
        if (mark != null) {
            info.getReturnValue().putString(TAG, mark);
        }
    }

    @Inject(method = "read", at = @At("RETURN"))
    private static void randomchunkworld$load(ServerLevel level, PoiManager poi, ChunkPos pos, CompoundTag tag,
                                              CallbackInfoReturnable<ProtoChunk> info) {
        if (!tag.contains(TAG, 8)) {
            return;
        }
        String mark = tag.getString(TAG);
        ProtoChunk chunk = info.getReturnValue();
        ((MarkHolder) chunk).randomchunk$setMark(mark);
        if (chunk instanceof ImposterProtoChunk imposter) {
            ((MarkHolder) imposter.getWrapped()).randomchunk$setMark(mark);
        }
    }
}
