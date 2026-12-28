/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Hands every step of a chunk to ChunkSteps. Before 1.21 the status of a chunk is also the step that leads to it.
 */
//? only <1.21
package woldan.thalassa.mixin;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.20.5
//~ import net.minecraft.world.level.chunk.status.ChunkStatus;
//~ import net.minecraft.world.level.chunk.status.ToFullChunk;
//~ import net.minecraft.world.level.chunk.status.WorldGenContext;
//? else
import com.mojang.datafixers.util.Either;
import java.util.function.Function;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
//? end
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.steps.ChunkSteps;

@Mixin(ChunkStatus.class)
abstract class ChunkStatusMixin {
    @Unique
    private <T> void thalassa$run(ServerLevel level, ChunkAccess chunk, boolean passing, Supplier<CompletableFuture<T>> step, CallbackInfoReturnable<CompletableFuture<T>> answer) {
        if (ChunkSteps.returned()) {
            return;
        }
        CompletableFuture<T> taken = ((ChunkSteps.Owner) level.getChunkSource().chunkMap).thalassa$steps().run((ChunkStatus) (Object) this, chunk, passing, step);
        if (taken != null) {
            answer.setReturnValue(taken);
        }
    }

    //? if >=1.20.5
    //~ @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    //~ private void thalassa$take(WorldGenContext context, Executor executor, ToFullChunk full, List<ChunkAccess> around, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> answer) {
        //~ thalassa$run(context.level(), around.get(around.size() / 2), false, () -> ((ChunkStatus) (Object) this).generate(context, executor, full, around), answer);
    //~ }

    //~ @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    //~ private void thalassa$pass(WorldGenContext context, ToFullChunk full, ChunkAccess chunk, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> answer) {
        //~ thalassa$run(context.level(), chunk, true, () -> ((ChunkStatus) (Object) this).load(context, full, chunk), answer);
    //~ }
    //? else
    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void thalassa$take(Executor executor, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates, ThreadedLevelLightEngine light,
            Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> full, List<ChunkAccess> around,
            CallbackInfoReturnable<CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> answer) {
        thalassa$run(level, around.get(around.size() / 2), false, () -> ((ChunkStatus) (Object) this).generate(executor, level, generator, templates, light, full, around), answer);
    }

    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void thalassa$pass(ServerLevel level, StructureTemplateManager templates, ThreadedLevelLightEngine light,
            Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> full, ChunkAccess chunk,
            CallbackInfoReturnable<CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> answer) {
        thalassa$run(level, chunk, true, () -> ((ChunkStatus) (Object) this).load(level, templates, light, full, chunk), answer);
    }
    //? end
}
