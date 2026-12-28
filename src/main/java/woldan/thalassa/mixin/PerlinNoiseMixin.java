/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Computes noise with Octaves.
 */
//? only <26.3
package woldan.thalassa.mixin;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.Switch;
import woldan.thalassa.noise.Octaves;

@Mixin(PerlinNoise.class)
abstract class PerlinNoiseMixin {
    @Shadow
    @Final
    private ImprovedNoise[] noiseLevels;
    @Shadow
    @Final
    private DoubleList amplitudes;
    @Shadow
    @Final
    private double lowestFreqInputFactor;
    @Shadow
    @Final
    private double lowestFreqValueFactor;
    @Unique
    private Octaves thalassa$octaves;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void thalassa$flatten(CallbackInfo info) {
        double[] scales = new double[noiseLevels.length];
        double[] weights = new double[noiseLevels.length * 2];
        double scale = lowestFreqInputFactor;
        double weight = lowestFreqValueFactor;
        for (int i = 0; i < noiseLevels.length; i++) {
            scales[i] = scale;
            weights[i * 2] = amplitudes.getDouble(i);
            weights[i * 2 + 1] = weight;
            scale *= 2.0;
            weight /= 2.0;
        }
        thalassa$octaves = Octaves.of(noiseLevels, scales, weights);
    }

    @Inject(method = "getValue(DDD)D", at = @At("HEAD"), cancellable = true)
    private void thalassa$value(double x, double y, double z, CallbackInfoReturnable<Double> answer) {
        if (Switch.NOISE.on()) {
            answer.setReturnValue(thalassa$octaves.value(x, y, z));
        }
    }
}
