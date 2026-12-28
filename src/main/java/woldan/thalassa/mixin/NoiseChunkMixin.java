/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Between the points where the game knows the shape of the land it draws straight lines, for every one of its values and for every block.
 * Most of them are never read. Here only the place inside the cell is kept, and a value is worked out when somebody asks for it.
 * It also keeps the Wiring of this chunk.
 * INVARIANT: the lines are drawn in the same order as in the game, height first, then x, then z, so not even the last digit changes.
 */
//? only <26.3
package woldan.thalassa.mixin;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.thalassa.Switch;
import woldan.thalassa.noise.CellPlace;
//? if <26.2
import woldan.thalassa.noise.Wiring;
//? end

@Mixin(NoiseChunk.class)
abstract class NoiseChunkMixin implements CellPlace {
    @Shadow
    private int cellStartBlockX;
    @Shadow
    int cellStartBlockY;
    @Shadow
    private int cellStartBlockZ;
    @Shadow
    int inCellX;
    @Shadow
    int inCellY;
    @Shadow
    int inCellZ;
    @Shadow
    long interpolationCounter;
    @Unique
    private double thalassa$x;
    @Unique
    private double thalassa$y;
    @Unique
    private double thalassa$z;

    //? if <26.2
    @Unique
    private Wiring thalassa$wiring;

    @ModifyArg(method = {"<init>", "cachedClimateSampler"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/DensityFunction;mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/DensityFunction;"))
    private DensityFunction.Visitor thalassa$wire(DensityFunction.Visitor game) {
        return thalassa$wireAll(game);
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/NoiseRouter;mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/NoiseRouter;"))
    private DensityFunction.Visitor thalassa$wireAll(DensityFunction.Visitor game) {
        if (!Switch.WIRING.on()) {
            return game;
        }
        if (thalassa$wiring == null) {
            thalassa$wiring = new Wiring(game);
        }
        return thalassa$wiring;
    }
    //? end

    @Inject(method = "updateForY", at = @At("HEAD"), cancellable = true)
    private void thalassa$keepY(int y, double part, CallbackInfo info) {
        if (Switch.LINES.on()) {
            inCellY = y - cellStartBlockY;
            thalassa$y = part;
            info.cancel();
        }
    }

    @Inject(method = "updateForX", at = @At("HEAD"), cancellable = true)
    private void thalassa$keepX(int x, double part, CallbackInfo info) {
        if (Switch.LINES.on()) {
            inCellX = x - cellStartBlockX;
            thalassa$x = part;
            info.cancel();
        }
    }

    @Inject(method = "updateForZ", at = @At("HEAD"), cancellable = true)
    private void thalassa$keepZ(int z, double part, CallbackInfo info) {
        if (Switch.LINES.on()) {
            inCellZ = z - cellStartBlockZ;
            interpolationCounter++;
            thalassa$z = part;
            info.cancel();
        }
    }

    @Override
    public double thalassa$partX() {
        return thalassa$x;
    }

    @Override
    public double thalassa$partY() {
        return thalassa$y;
    }

    @Override
    public double thalassa$partZ() {
        return thalassa$z;
    }
}
