package dev.claudeclient.util;

import java.util.Random;

/** How long someone keeps a key down or an item in the hand, for example sneaking after a block is placed. */
public final class SneakTiming {
    private static final double TICK = 50;

    private final Random random;
    /** Slowly wandering rhythm: a bridge gets a bit slower or faster over time. */
    private double rhythm;

    public SneakTiming(Random random) {
        this.random = random;
    }

    /**
     * Keys only count once per tick. Always rounding the same way would leave two or three different timings, so the
     * part of a tick that is left over decides how likely one more tick is.
     *
     * @param lingerChance percent of the times that get between minLinger and maxLinger on top
     * @return ticks
     */
    public int next(double min, double max, double lingerChance, double minLinger, double maxLinger) {
        rhythm = rhythm * 0.9 + random.nextGaussian() * 0.08;
        double share = 0.5 + rhythm + random.nextGaussian() * 0.3;
        // Cutting off at the ends would make exactly those two times common.
        if (share < 0 || share > 1) share = random.nextDouble();
        double delay = between(min, max, share);
        if (random.nextDouble() * 100 < lingerChance) delay += between(minLinger, maxLinger, random.nextDouble());
        return (int) (delay / TICK + random.nextDouble());
    }

    /** The two ends may be the wrong way around, since each has its own slider. */
    private static double between(double one, double other, double share) {
        return Math.min(one, other) + Math.abs(other - one) * share;
    }
}
