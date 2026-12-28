/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Holds the faster ways against the ones of the game, bit for bit.
 */
package woldan.thalassa.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class NoiseTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void noiseHasTheSameBits() {
        Random random = new Random(1);
        double[] amplitudes = {1.5, 0, 1, 2, 0, 0.5};
        for (int round = 0; round < 50; round++) {
            int octave = -random.nextInt(6, 12);
            PerlinNoise game = PerlinNoise.create(RandomSource.create(round), octave, amplitudes[0], 0, 1, 2, 0, 0.5);
            int n = amplitudes.length;
            ImprovedNoise[] levels = new ImprovedNoise[n];
            double[] scales = new double[n];
            double[] weights = new double[n * 2];
            for (int i = 0; i < n; i++) {
                levels[i] = game.getOctaveNoise(n - 1 - i);
                scales[i] = Math.pow(2, octave + i);
                weights[i * 2] = amplitudes[i];
                weights[i * 2 + 1] = Math.pow(2, n - 1) / (Math.pow(2, n) - 1) / Math.pow(2, i);
            }
            Octaves mine = Octaves.of(levels, scales, weights);
            for (int i = 0; i < 5000; i++) {
                double wide = i % 5 == 0 ? 6e7 : i % 5 == 1 ? 1 : 3e5;
                double x = i % 7 == 0 ? random.nextInt(-3000, 3000) * 4 : random.nextDouble(-wide, wide);
                double y = i % 3 == 0 ? 0 : random.nextInt(-64, 320);
                double z = random.nextDouble(-wide, wide);
                assertEquals(Double.doubleToRawLongBits(game.getValue(x, y, z)), Double.doubleToRawLongBits(mine.value(x, y, z)), x + " " + y + " " + z);
            }
        }
    }

    @Test
    void hillsHaveTheSameBits() {
        Random random = new Random(3);
        double[][] shapes = {{0.25, 0.125, 80, 160, 8}, {0.25, 0.375, 80, 60, 8}, {0.25, 0.25, 80, 160, 4}, {1, 1, 80, 160, 1}};
        for (double[] shape : shapes) {
            BlendedNoise game = new BlendedNoise(RandomSource.create(7), shape[0], shape[1], shape[2], shape[3], shape[4]);
            LandNoise mine = new LandNoise(levels(game.minLimitNoise, 16), levels(game.maxLimitNoise, 16), levels(game.mainNoise, 8), shape[2], shape[3], 684.412 * shape[1] * shape[4]);
            for (int i = 0; i < 20000; i++) {
                int wide = i % 3 == 0 ? 30000000 : 5000;
                int x = random.nextInt(-wide, wide);
                int y = random.nextInt(-80, 330);
                int z = random.nextInt(-wide, wide);
                double value = mine.value(x * (684.412 * shape[0]), y * (684.412 * shape[1]), z * (684.412 * shape[0]));
                assertEquals(Double.doubleToRawLongBits(game.compute(new DensityFunction.SinglePointContext(x, y, z))), Double.doubleToRawLongBits(value), x + " " + y + " " + z);
            }
        }
    }

    private static Octaves levels(PerlinNoise noise, int count) {
        ImprovedNoise[] levels = new ImprovedNoise[count];
        double[] scales = new double[count];
        for (int i = 0; i < count; i++) {
            levels[i] = noise.getOctaveNoise(i);
            scales[i] = Math.pow(2, -i);
        }
        return Octaves.of(levels, scales, new double[count * 2]);
    }

    @Test
    void biomesAreTheSame() {
        Random random = new Random(2);
        for (int size : new int[] {1, 2, 6, 7, 40, 700, 5000}) {
            List<Pair<Climate.ParameterPoint, Integer>> points = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                Climate.Parameter[] sides = new Climate.Parameter[6];
                for (int j = 0; j < 6; j++) {
                    // Few steps, so that many boxes touch and many places are equally far from two of them
                    float a = random.nextInt(-10, 10) / 10f;
                    float b = random.nextInt(-10, 10) / 10f;
                    sides[j] = Climate.Parameter.span(Math.min(a, b), Math.max(a, b));
                }
                points.add(Pair.of(Climate.parameters(sides[0], sides[1], sides[2], sides[3], sides[4], sides[5], random.nextInt(3) / 10f), i));
            }
            Climate.ParameterList<Integer> game = new Climate.ParameterList<>(points);
            List<Integer> values = new ArrayList<>();
            ClosestBox mine = new ClosestBox(box(game.index.root, values));
            for (int i = 0; i < 4000; i++) {
                Climate.TargetPoint at = Climate.target(side(random), side(random), side(random), side(random), side(random), side(random));
                assertEquals(game.findValue(at), values.get(mine.find(at.temperature(), at.humidity(), at.continentalness(), at.erosion(), at.depth(), at.weirdness(), 0)));
            }
        }
    }

    private static float side(Random random) {
        return random.nextInt(-15, 15) / 10f;
    }

    private static ClosestBox.Box box(Climate.RTree.Node<Integer> node, List<Integer> values) {
        long[] low = new long[7];
        long[] high = new long[7];
        for (int i = 0; i < 7; i++) {
            low[i] = node.parameterSpace[i].min();
            high[i] = node.parameterSpace[i].max();
        }
        List<ClosestBox.Box> below = new ArrayList<>();
        if (node instanceof Climate.RTree.SubTree<Integer> tree) {
            for (Climate.RTree.Node<Integer> child : tree.children) {
                below.add(box(child, values));
            }
        } else {
            values.add(((Climate.RTree.Leaf<Integer>) node).value);
        }
        return new ClosestBox.Box(low, high, below);
    }
}
