/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Water and lava under the ground. For every empty block, also those in the sky, the game looks for the nearest three of twelve
 * springs and lets them push against each other.
 * Every spring has a height its fluid reaches. More than five blocks above the highest of the twelve all three are dry there and the
 * push between any two is zero or less, so the block stays empty no matter which three are the nearest.
 * INVARIANT: only for a density of zero or less and only after the lava at the bottom of the world was ruled out.
 * INVARIANT: only while the land is filled. Caves read the mark for flowing fluid that an earlier block left behind, so for them and
 * for the lowest blocks, the last ones to be filled, the game has to work it out in full.
 */
//? only <1.21.9
package woldan.thalassa.mixin;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.Switch;

@Mixin(Aquifer.NoiseBasedAquifer.class)
abstract class AquiferMixin {
    @Shadow
    @Final
    private PositionalRandomFactory positionalRandomFactory;
    @Shadow
    @Final
    private long[] aquiferLocationCache;
    @Shadow
    @Final
    private Aquifer.FluidPicker globalFluidPicker;
    @Shadow
    @Final
    private int minGridY;
    @Shadow
    private boolean shouldScheduleFluidUpdate;
    /** For every group of twelve springs the lowest height that is dry for sure, the largest number where that is not known yet. */
    @Unique
    private int[] thalassa$dry;

    @Shadow
    private int getIndex(int x, int y, int z) {
        throw new AssertionError();
    }

    @Shadow
    private Aquifer.FluidStatus getAquiferStatus(long place) {
        throw new AssertionError();
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void thalassa$prepare(CallbackInfo info) {
        thalassa$dry = new int[aquiferLocationCache.length];
        Arrays.fill(thalassa$dry, Integer.MAX_VALUE);
    }

    @Inject(method = "computeSubstance", at = @At("HEAD"), cancellable = true)
    private void thalassa$sky(DensityFunction.FunctionContext place, double density, CallbackInfoReturnable<BlockState> answer) {
        if (density > 0 || !(place instanceof NoiseChunk) || !Switch.SPRINGS.on()) {
            return;
        }
        int x = place.blockX();
        int y = place.blockY();
        int z = place.blockZ();
        int gridX = x - 5 >> 4;
        int gridY = Math.floorDiv(y + 1, 12);
        int gridZ = z - 5 >> 4;
        if (gridY <= minGridY + 2) {
            return;
        }
        int group = getIndex(gridX, gridY, gridZ);
        int dry = thalassa$dry[group];
        if (dry == Integer.MAX_VALUE) {
            dry = thalassa$dry[group] = thalassa$measure(gridX, gridY, gridZ);
        }
        if (y >= dry && !globalFluidPicker.computeFluid(x, y, z).at(y).is(Blocks.LAVA)) {
            shouldScheduleFluidUpdate = false;
            answer.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }

    @Unique
    private int thalassa$measure(int gridX, int gridY, int gridZ) {
        int highest = Integer.MIN_VALUE + 1000;
        for (int i = 0; i < 12; i++) {
            int x = gridX + (i & 1);
            int y = gridY - 1 + i / 4;
            int z = gridZ + (i >> 1 & 1);
            int index = getIndex(x, y, z);
            long spring = aquiferLocationCache[index];
            if (spring == Long.MAX_VALUE) {
                // The same place the game would roll, it keeps it in the same list
                RandomSource random = positionalRandomFactory.at(x, y, z);
                spring = BlockPos.asLong(x * 16 + random.nextInt(10), y * 12 + random.nextInt(9), z * 16 + random.nextInt(10));
                aquiferLocationCache[index] = spring;
            }
            highest = Math.max(highest, ((FluidStatusAccess) (Object) getAquiferStatus(spring)).thalassa$level());
        }
        return highest + 5;
    }
}
