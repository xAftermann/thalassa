/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * One order of steps for each dimension.
 */
package woldan.thalassa.mixin;

import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import woldan.thalassa.steps.ChunkSteps;

@Mixin(ChunkMap.class)
abstract class ChunkMapMixin implements ChunkSteps.Owner {
    @Unique
    private final ChunkSteps thalassa$steps = new ChunkSteps();

    @Override
    public ChunkSteps thalassa$steps() {
        return thalassa$steps;
    }
}
