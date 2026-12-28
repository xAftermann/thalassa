/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Computes the hills of the land with LandNoise.
 */
//? only <26.3
package woldan.thalassa.mixin;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.Switch;
import woldan.thalassa.noise.LandNoise;
import woldan.thalassa.noise.Octaves;

@Mixin(BlendedNoise.class)
abstract class BlendedNoiseMixin {
    @Shadow
    @Final
    private PerlinNoise minLimitNoise;
    @Shadow
    @Final
    private PerlinNoise maxLimitNoise;
    @Shadow
    @Final
    private PerlinNoise mainNoise;
    @Shadow
    @Final
    private double xzMultiplier;
    @Shadow
    @Final
    private double yMultiplier;
    @Shadow
    @Final
    private double xzFactor;
    @Shadow
    @Final
    private double yFactor;
    @Shadow
    @Final
    private double smearScaleMultiplier;
    /** Made at the first question. Two threads may both make it, both get the same. */
    @Unique
    private volatile LandNoise thalassa$noise;

    @Inject(method = "compute", at = @At("HEAD"), cancellable = true)
    private void thalassa$value(DensityFunction.FunctionContext place, CallbackInfoReturnable<Double> answer) {
        if (!Switch.NOISE.on()) {
            return;
        }
        LandNoise noise = thalassa$noise;
        if (noise == null) {
            noise = new LandNoise(thalassa$octaves(minLimitNoise, 16), thalassa$octaves(maxLimitNoise, 16), thalassa$octaves(mainNoise, 8), xzFactor, yFactor, yMultiplier * smearScaleMultiplier);
            thalassa$noise = noise;
        }
        answer.setReturnValue(noise.value(place.blockX() * xzMultiplier, place.blockY() * yMultiplier, place.blockZ() * xzMultiplier));
    }

    @Unique
    private static Octaves thalassa$octaves(PerlinNoise noise, int count) {
        ImprovedNoise[] levels = new ImprovedNoise[count];
        double[] scales = new double[count];
        for (int i = 0; i < count; i++) {
            levels[i] = noise.getOctaveNoise(i);
            scales[i] = 1.0 / (1 << i);
        }
        return Octaves.of(levels, scales, new double[count * 2]);
    }
}
