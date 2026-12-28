/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Asks only those buildings that can reach a block, see Ground.
 */
//? only <1.21.9
package woldan.thalassa.mixin;

import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.Arrays;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.Switch;
import woldan.thalassa.noise.Ground;

@Mixin(Beardifier.class)
abstract class BeardifierMixin implements DensityFunctions.BeardifierOrMarker {
    @Shadow
    @Final
    private ObjectListIterator<Beardifier.Rigid> pieceIterator;
    @Shadow
    @Final
    private ObjectListIterator<JigsawJunction> junctionIterator;
    @Unique
    private Ground thalassa$ground;

    @Shadow
    //? if >=1.20.5
    private static double getBuryContribution(double x, double y, double z) {
    //? else
    //~ private static double getBuryContribution(int x, int y, int z) {
    //? end
        throw new AssertionError();
    }

    @Shadow
    private static double getBeardContribution(int x, int y, int z, int height) {
        throw new AssertionError();
    }

    @Unique
    private Ground thalassa$ground() {
        if (thalassa$ground == null) {
            thalassa$ground = new Ground(pieceIterator, junctionIterator);
        }
        return thalassa$ground;
    }

    @Inject(method = "compute", at = @At("HEAD"), cancellable = true)
    private void thalassa$near(DensityFunction.FunctionContext place, CallbackInfoReturnable<Double> answer) {
        if (Switch.BEARD.on()) {
            answer.setReturnValue(thalassa$sum(place.blockX(), place.blockY(), place.blockZ()));
        }
    }

    @Unique
    private double thalassa$sum(int x, int y, int z) {
        Ground ground = thalassa$ground();
        if (ground.empty()) {
            return 0;
        }
        ground.enter(x, y, z);
        double sum = 0;
        for (int i = 0; i < ground.boxCount(); i++) {
            Beardifier.Rigid one = ground.box(i);
            BoundingBox box = one.box();
            int sideX = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
            int sideZ = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
            int floor = box.minY() + one.groundLevelDelta();
            int above = y - floor;
            sum += switch (one.terrainAdjustment()) {
                case NONE -> 0.0;
                //? if >=1.20.5
                case BURY -> getBuryContribution(sideX, above / 2.0, sideZ);
                //? else
                //~ case BURY -> getBuryContribution(sideX, above, sideZ);
                //? end
                case BEARD_THIN -> getBeardContribution(sideX, above, sideZ, above) * 0.8;
                case BEARD_BOX -> getBeardContribution(sideX, Math.max(0, Math.max(floor - y, y - box.maxY())), sideZ, above) * 0.8;
                //? if >=1.20.5
                case ENCAPSULATE -> getBuryContribution(sideX / 2.0, Math.max(0, Math.max(box.minY() - y, y - box.maxY())) / 2.0, sideZ / 2.0) * 0.8;
                //? end
            };
        }
        for (int i = 0; i < ground.jointCount(); i++) {
            JigsawJunction one = ground.joint(i);
            int above = y - one.getSourceGroundY();
            sum += getBeardContribution(x - one.getSourceX(), above, z - one.getSourceZ(), above) * 0.4;
        }
        return sum;
    }

    @Override
    public void fillArray(double[] values, DensityFunction.ContextProvider places) {
        if (Switch.BEARD.on() && thalassa$ground().empty()) {
            Arrays.fill(values, 0.0);
        } else {
            places.fillAllDirectly(values, this);
        }
    }
}
