/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * The noise that gives the land its hills: two noises and a third one that says how much of each.
 * In: a place, already stretched. Out: a value the game goes on with.
 *
 * INVARIANT: octaves are added in the order of the game, from the coarsest scale 1 down by halves, and each is divided by its scale.
 */
//? only <26.3
package woldan.thalassa.noise;

public final class LandNoise {
    private final Octaves low;
    private final Octaves high;
    private final Octaves choice;
    private final double widthFactor;
    private final double heightFactor;
    private final double step;

    /** The octaves lie in the order they are added in, the scale of each is 1, 1/2, 1/4 and so on. */
    public LandNoise(Octaves low, Octaves high, Octaves choice, double widthFactor, double heightFactor, double step) {
        this.low = low;
        this.high = high;
        this.choice = choice;
        this.widthFactor = widthFactor;
        this.heightFactor = heightFactor;
        this.step = step;
    }

    public double value(double x, double y, double z) {
        double part = (sum(choice, x / widthFactor, y / heightFactor, z / widthFactor, step / heightFactor) / 10.0 + 1.0) / 2.0;
        // Only at the ends one of the two is enough
        double from = part >= 1 ? 0 : sum(low, x, y, z, step);
        double to = part <= 0 ? 0 : sum(high, x, y, z, step);
        from /= 512.0;
        to /= 512.0;
        return (part < 0 ? from : part > 1 ? to : from + part * (to - from)) / 128.0;
    }

    private static double sum(Octaves noise, double x, double y, double z, double step) {
        double sum = 0;
        for (int i = 0; i < noise.size(); i++) {
            double scale = noise.scale(i);
            sum += noise.stepped(i, x * scale, y * scale, z * scale, step * scale, y * scale) / scale;
        }
        return sum;
    }
}
