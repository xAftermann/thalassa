/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Noise in several octaves, the same numbers as the ones of the game down to the last digit.
 * In: the tables and offsets of every octave. Out: their sum at a place.
 *
 * Everything lies in flat arrays and one loop does the work, the game goes through six small objects and methods for each corner.
 * INVARIANT: every sum and product is taken in the same order as in the game.
 */
//? only <26.3
package woldan.thalassa.noise;

import java.util.Arrays;
import java.util.Objects;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

public final class Octaves {
    /** The sixteen directions of the slopes, four numbers for each so that the place is a shift. */
    private static final double[] SLOPES = {
        1, 1, 0, 0, -1, 1, 0, 0, 1, -1, 0, 0, -1, -1, 0, 0, 1, 0, 1, 0, -1, 0, 1, 0, 1, 0, -1, 0, -1, 0, -1, 0,
        0, 1, 1, 0, 0, -1, 1, 0, 0, 1, -1, 0, 0, -1, -1, 0, 1, 1, 0, 0, 0, -1, 1, 0, -1, 1, 0, 0, 0, -1, -1, 0
    };
    private static final double PERIOD = 3.3554432E7;
    private final byte[][] tables;
    private final double[] offsets;
    private final double[] scales;
    private final double[] weights;

    private Octaves(byte[][] tables, double[] offsets, double[] scales, double[] weights) {
        this.tables = tables;
        this.offsets = offsets;
        this.scales = scales;
        this.weights = weights;
    }

    /** @param levels the octaves of the game, null where one is missing, with a scale and two weights for each */
    public static Octaves of(ImprovedNoise[] levels, double[] scales, double[] weights) {
        int count = (int) Arrays.stream(levels).filter(Objects::nonNull).count();
        Octaves out = new Octaves(new byte[count][], new double[count * 3], new double[count], new double[count * 2]);
        int at = 0;
        for (int i = 0; i < levels.length; i++) {
            ImprovedNoise level = levels[i];
            if (level != null) {
                out.tables[at] = level.p;
                out.offsets[at * 3] = level.xo;
                out.offsets[at * 3 + 1] = level.yo;
                out.offsets[at * 3 + 2] = level.zo;
                out.scales[at] = scales[i];
                out.weights[at * 2] = weights[i * 2];
                out.weights[at * 2 + 1] = weights[i * 2 + 1];
                at++;
            }
        }
        return out;
    }

    public double value(double x, double y, double z) {
        double sum = 0;
        for (int i = 0; i < tables.length; i++) {
            double scale = scales[i];
            double atX = wrap(x * scale) + offsets[i * 3];
            double atY = wrap(y * scale) + offsets[i * 3 + 1];
            double atZ = wrap(z * scale) + offsets[i * 3 + 2];
            int cellX = floor(atX);
            int cellY = floor(atY);
            int cellZ = floor(atZ);
            sum += weights[i * 2] * corners(tables[i], cellX, cellY, cellZ, atX - cellX, atY - cellY, atZ - cellZ, atY - cellY) * weights[i * 2 + 1];
        }
        return sum;
    }

    /**
     * One octave for the shape of the land. Its slopes are taken at steps of a certain height, that makes cliffs and flat tops.
     * @param level which octave of this noise
     * @param step the height of a step
     * @param limit no step is taken from higher than this inside a cell, below zero for no limit
     */
    double stepped(int level, double x, double y, double z, double step, double limit) {
        double atX = wrap(x) + offsets[level * 3];
        double atY = wrap(y) + offsets[level * 3 + 1];
        double atZ = wrap(z) + offsets[level * 3 + 2];
        int cellX = floor(atX);
        int cellY = floor(atY);
        int cellZ = floor(atZ);
        double partY = atY - cellY;
        double down = step == 0 ? 0 : floor((limit >= 0 && limit < partY ? limit : partY) / step + 1.0E-7F) * step;
        return corners(tables[level], cellX, cellY, cellZ, atX - cellX, partY - down, atZ - cellZ, partY);
    }

    int size() {
        return tables.length;
    }

    double scale(int level) {
        return scales[level];
    }

    private static double wrap(double value) {
        double turns = value / PERIOD + 0.5;
        long whole = (long) turns;
        return value - (double) (turns < whole ? whole - 1 : whole) * PERIOD;
    }

    private static int floor(double value) {
        int whole = (int) value;
        return value < whole ? whole - 1 : whole;
    }

    private static double corners(byte[] table, int cellX, int cellY, int cellZ, double x, double y, double z, double height) {
        int left = table[cellX & 255] & 255;
        int right = table[cellX + 1 & 255] & 255;
        int leftLow = (table[left + cellY & 255] & 255) + cellZ;
        int leftHigh = (table[left + cellY + 1 & 255] & 255) + cellZ;
        int rightLow = (table[right + cellY & 255] & 255) + cellZ;
        int rightHigh = (table[right + cellY + 1 & 255] & 255) + cellZ;
        double x1 = x - 1;
        double y1 = y - 1;
        double z1 = z - 1;
        double a = slope(table[leftLow & 255], x, y, z);
        double b = slope(table[rightLow & 255], x1, y, z);
        double c = slope(table[leftHigh & 255], x, y1, z);
        double d = slope(table[rightHigh & 255], x1, y1, z);
        double e = slope(table[leftLow + 1 & 255], x, y, z1);
        double f = slope(table[rightLow + 1 & 255], x1, y, z1);
        double g = slope(table[leftHigh + 1 & 255], x, y1, z1);
        double h = slope(table[rightHigh + 1 & 255], x1, y1, z1);
        double partX = smooth(x);
        double partY = smooth(height);
        double front = between(partY, between(partX, a, b), between(partX, c, d));
        double back = between(partY, between(partX, e, f), between(partX, g, h));
        return between(smooth(z), front, back);
    }

    private static double slope(byte entry, double x, double y, double z) {
        int at = (entry & 15) << 2;
        return SLOPES[at] * x + SLOPES[at + 1] * y + SLOPES[at + 2] * z;
    }

    private static double smooth(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double between(double part, double from, double to) {
        return from + part * (to - from);
    }
}
