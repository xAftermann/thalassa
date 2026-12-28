/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Curves ask the same few formulas at every point, see Wiring.
 */
//? only <26.2
package woldan.thalassa.mixin;

//? if fabric || neoforge && >=1.20.3
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? end
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if forge || neoforge && <1.20.3
//~ import org.spongepowered.asm.mixin.injection.Redirect;
//? end
import woldan.thalassa.noise.Wiring;

@Mixin(DensityFunctions.Spline.Coordinate.class)
abstract class SplineCoordinateMixin {
    //? if forge || neoforge && <1.20.3
    //~ @Redirect(method = "mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/DensityFunctions$Spline$Coordinate;", at = @At(value = "INVOKE",
            //~ target = "Lnet/minecraft/world/level/levelgen/DensityFunction;mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/DensityFunction;"))
    //~ private DensityFunction thalassa$once(DensityFunction branch, DensityFunction.Visitor visitor) {
        //~ return visitor instanceof Wiring wiring ? wiring.once(branch, () -> branch.mapAll(visitor)) : branch.mapAll(visitor);
    //~ }
    //? else
    @WrapOperation(method = "mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/DensityFunctions$Spline$Coordinate;", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/DensityFunction;mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/DensityFunction;"))
    private DensityFunction thalassa$once(DensityFunction branch, DensityFunction.Visitor visitor, Operation<DensityFunction> game) {
        return visitor instanceof Wiring wiring ? wiring.once(branch, () -> game.call(branch, visitor)) : game.call(branch, visitor);
    }
    //? end
}
