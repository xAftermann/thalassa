/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Connects the formulas of the land with the memory of one chunk.
 * In: a formula of the game. Out: the same formula with that memory in it.
 *
 * The formulas are a tree in which the same branches hang in hundreds of places. The game walks down each of them every time and then
 * finds out that it knows the result. Here a branch that was walked before is recognized at its top.
 */
//? only <26.2
package woldan.thalassa.noise;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.level.levelgen.DensityFunction;

public final class Wiring implements DensityFunction.Visitor {
    private final DensityFunction.Visitor game;
    private final Map<DensityFunction, DensityFunction> branches = new IdentityHashMap<>();

    public Wiring(DensityFunction.Visitor game) {
        this.game = game;
    }

    @Override
    public DensityFunction apply(DensityFunction formula) {
        return game.apply(formula);
    }

    @Override
    public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noise) {
        return game.visitNoise(noise);
    }

    /** What the branch was turned into before, or what the walk turns it into now. */
    public DensityFunction once(DensityFunction branch, Supplier<DensityFunction> walk) {
        DensityFunction known = branches.get(branch);
        if (known == null) {
            known = walk.get();
            branches.put(branch, known);
        }
        return known;
    }
}
