package dev.claudeclient.util;

import java.util.Random;

/**
 * Produces the time between clicks for a clicking technique.
 *
 * <p>Real clicking is not "a fixed delay plus uniform noise". Delays lean towards the slow side, the speed
 * wanders over seconds, techniques have their own rhythm, and hands get tired. Each is modelled separately.
 */
public final class ClickPattern {
    public enum Style { SINGLE, JITTER, BUTTERFLY, DRAG }

    private final Random random;
    /** Current habits, so two launches or two players never share the same statistics. */
    private double pace, fingerGap;

    private double drift;
    private double fatigue;
    private boolean secondFinger;
    private double owed;
    private int burst;

    public ClickPattern(Random random) {
        this.random = random;
        changeHabits();
    }

    /** Picks a new personal pace and finger rhythm, like changing the grip on the mouse. */
    public void changeHabits() {
        pace = 1 + random.nextGaussian() * 0.04;
        fingerGap = 0.1 + random.nextDouble() * 0.28;
    }

    /**
     * @param cps        average clicks per second when rested
     * @param randomness 0 for a fixed rhythm, 1 for natural, above 1 for sloppy
     * @param stamina    seconds of clicking until mostly exhausted, 0 to never tire
     * @return milliseconds until the next click
     */
    public double next(Style style, double cps, double randomness, double stamina) {
        double mean = 1000 / cps;
        if (randomness > 0) {
            drift = drift * 0.97 + random.nextGaussian() * 0.025 * randomness;
            mean *= Math.exp(drift) * (1 + (pace - 1) * randomness);
        }
        mean *= 1 + 0.35 * fatigue;
        double delay = Math.max(5, shape(style, mean, randomness * (1 + 0.6 * fatigue)));
        if (stamina > 0) fatigue += (1 - fatigue) * (1 - Math.exp(-delay / (stamina * 500)));
        else fatigue = 0;
        return delay;
    }

    private double shape(Style style, double mean, double randomness) {
        switch (style) {
            case BUTTERFLY:
                // Two fingers take turns; one lands closer behind the other. Sometimes both land at once.
                secondFinger = !secondFinger;
                double gap = mean * (secondFinger ? 1 - fingerGap : 1 + fingerGap) + owed;
                owed = 0;
                if (secondFinger && random.nextDouble() < 0.05 * randomness) {
                    double together = 8 + random.nextDouble() * 18;
                    owed = Math.max(0, gap - together);
                    return together;
                }
                return spread(gap, 0.17 * randomness);
            case DRAG:
                // A fast burst while the finger slides over the button, then a pause to move it back.
                if (burst-- > 0) return spread(mean * 0.6, 0.2 * randomness);
                burst = 9 + (int) (random.nextInt(12) * Math.min(1, randomness));
                return spread(mean * (1 + 0.4 * burst), 0.22 * randomness);
            case JITTER:
                return hesitate(spread(mean, 0.23 * randomness), randomness);
            default:
                return hesitate(spread(mean, 0.16 * randomness), randomness);
        }
    }

    /** Log-normal around the mean: never negative, with a longer tail on the slow side. */
    private double spread(double mean, double sigma) {
        return mean * Math.exp(random.nextGaussian() * sigma - sigma * sigma / 2);
    }

    private double hesitate(double delay, double randomness) {
        return random.nextDouble() < 0.012 * randomness ? delay * (1.6 + random.nextDouble()) : delay;
    }

    /** Recovers from exhaustion while not clicking. */
    public void rest(double millis, double stamina) {
        if (stamina > 0) fatigue *= Math.exp(-millis / (stamina * 350));
        burst = 0;
        owed = 0;
    }

    public double getFatigue() {
        return fatigue;
    }
}
