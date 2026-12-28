/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * One of the values NoiseChunkMixin speaks of. It is worked out here when it is read.
 */
//? only <26.3
package woldan.thalassa.mixin;

//? if fabric || neoforge && >=1.20.3
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
//? end
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//? if forge || neoforge && <1.20.3
//~ import org.spongepowered.asm.mixin.injection.Redirect;
//? end
import woldan.thalassa.Switch;
import woldan.thalassa.noise.CellPlace;

@Mixin(NoiseChunk.NoiseInterpolator.class)
abstract class NoiseInterpolatorMixin {
    @Shadow
    private double value;
    @Shadow
    private double noise000;
    @Shadow
    private double noise001;
    @Shadow
    private double noise100;
    @Shadow
    private double noise101;
    @Shadow
    private double noise010;
    @Shadow
    private double noise011;
    @Shadow
    private double noise110;
    @Shadow
    private double noise111;

    //? if forge || neoforge && <1.20.3
    //~ @Redirect(method = "compute", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/world/level/levelgen/NoiseChunk$NoiseInterpolator;value:D"))
    //~ private double thalassa$read(NoiseChunk.NoiseInterpolator self, DensityFunction.FunctionContext place) {
        //~ return thalassa$now(value, place);
    //~ }
    //? else
    @ModifyExpressionValue(method = "compute", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/world/level/levelgen/NoiseChunk$NoiseInterpolator;value:D"))
    private double thalassa$read(double old, @Local(argsOnly = true) DensityFunction.FunctionContext place) {
        return thalassa$now(old, place);
    }
    //? end

    @Unique
    private double thalassa$now(double old, DensityFunction.FunctionContext place) {
        if (!Switch.LINES.on()) {
            return old;
        }
        CellPlace cell = (CellPlace) place;
        double x = cell.thalassa$partX();
        double y = cell.thalassa$partY();
        return Mth.lerp(cell.thalassa$partZ(),
                Mth.lerp(x, Mth.lerp(y, noise000, noise010), Mth.lerp(y, noise100, noise110)),
                Mth.lerp(x, Mth.lerp(y, noise001, noise011), Mth.lerp(y, noise101, noise111)));
    }
}
