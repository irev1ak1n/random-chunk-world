package dev.randomchunk.mod.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Either;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import dev.randomchunk.mod.LegacyHook;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;

/** Vanilla lights chunks before neighbours finish features; this makes the light step wait for them. */
@Mixin(ChunkStatus.class)
public abstract class ChunkStatusMixin {
    @Shadow
    @Final
    @Mutable
    private static List<ChunkStatus> STATUS_BY_RANGE;

    @Shadow
    @Final
    @Mutable
    private static IntList RANGE_BY_STATUS;

    /**
     * Vanilla lets a chunk next to a loaded one light itself when its own neighbours only carved. Features now have
     * to be done one ring further out, and the table that maps rings to statuses shifts to say so.
     */
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void randomchunkworld$widenRings(CallbackInfo info) {
        ChunkStatus starts = ChunkStatus.STRUCTURE_STARTS;
        STATUS_BY_RANGE = ImmutableList.of(ChunkStatus.FULL, ChunkStatus.INITIALIZE_LIGHT, ChunkStatus.FEATURES,
                ChunkStatus.CARVERS, ChunkStatus.BIOMES, starts, starts, starts, starts, starts, starts, starts,
                starts);
        IntArrayList ranges = new IntArrayList(ChunkStatus.getStatusList().size());
        int ring = 0;
        for (int index = ChunkStatus.getStatusList().size() - 1; index >= 0; index--) {
            while (ring + 1 < STATUS_BY_RANGE.size() && index <= STATUS_BY_RANGE.get(ring + 1).getIndex()) {
                ring++;
            }
            ranges.add(0, ring);
        }
        RANGE_BY_STATUS = ranges;
    }

    @ModifyArg(
            method = "<clinit>",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkStatus;register(Ljava/lang/String;Lnet/minecraft/world/level/chunk/ChunkStatus;IZLjava/util/EnumSet;Lnet/minecraft/world/level/chunk/ChunkStatus$ChunkType;Lnet/minecraft/world/level/chunk/ChunkStatus$GenerationTask;Lnet/minecraft/world/level/chunk/ChunkStatus$LoadingTask;)Lnet/minecraft/world/level/chunk/ChunkStatus;",
                    ordinal = 0),
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=initialize_light")),
            index = 2)
    private static int randomchunkworld$waitForNeighbourFeatures(int original) {
        return Math.max(original, 8);
    }

    @Inject(method = "generate", at = @At("HEAD"))
    private void randomchunkworld$randomize(Executor executor, ServerLevel level, ChunkGenerator generator,
                                            StructureTemplateManager templates, ThreadedLevelLightEngine lights,
                                            Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> loader,
                                            List<ChunkAccess> square,
                                            CallbackInfoReturnable<CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> info) {
        if ((Object) this == ChunkStatus.INITIALIZE_LIGHT) {
            ChunkAccess chunk = square.get(square.size() / 2);
            LegacyHook.run(level, square, chunk);
        }
    }
}
