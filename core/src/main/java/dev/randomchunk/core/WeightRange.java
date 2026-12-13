package dev.randomchunk.core;

/** The relative weight of a category in one region is drawn from this range. */
public record WeightRange(double min, double max) {
    public static final WeightRange ZERO = new WeightRange(0, 0);

    public WeightRange {
        if (!(min >= 0) || !(max >= min) || Double.isInfinite(max)) {
            throw new IllegalArgumentException("weight range must satisfy 0 <= min <= max: " + min + ".." + max);
        }
    }

    public static WeightRange fixed(double value) {
        return new WeightRange(value, value);
    }

    public boolean isZero() {
        return max <= 0;
    }

    /** Maps a number in [0, 1) onto the range. */
    public double at(double unit) {
        return min + unit * (max - min);
    }

    public double mean() {
        return (min + max) / 2;
    }
}
