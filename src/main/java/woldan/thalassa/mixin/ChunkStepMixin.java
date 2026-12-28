/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Hands every step of a chunk to ChunkSteps.
 */
//? only >=1.21
package woldan.thalassa.mixin;

import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.steps.ChunkSteps;

@Mixin(ChunkStep.class)
abstract class ChunkStepMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void thalassa$take(WorldGenContext context, StaticCache2D<GenerationChunkHolder> around, ChunkAccess chunk, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> answer) {
        if (ChunkSteps.returned()) {
            return;
        }
        ChunkStep step = (ChunkStep) (Object) this;
        ChunkStatus status = step.targetStatus();
        CompletableFuture<ChunkAccess> taken = ((ChunkSteps.Owner) context.level().getChunkSource().chunkMap).thalassa$steps()
                .run(status, chunk, chunk.getPersistedStatus().isOrAfter(status), () -> step.apply(context, around, chunk));
        if (taken != null) {
            answer.setReturnValue(taken);
        }
    }
}
