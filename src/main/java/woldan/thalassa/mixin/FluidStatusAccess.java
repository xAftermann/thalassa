/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * The height a fluid reaches.
 */
//? only <1.21.9
package woldan.thalassa.mixin;

import net.minecraft.world.level.levelgen.Aquifer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Aquifer.FluidStatus.class)
interface FluidStatusAccess {
    @Accessor("fluidLevel")
    int thalassa$level();
}
