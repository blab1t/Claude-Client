package dev.claudeclient.util;

import java.util.Random;

/** A quick turn away and back, spread over ticks. It starts slowly, and strays up or down on the way. */
public final class Flick {
    /** Degrees. Further up or down would not look like straying anymore. */
    private static final double MOST_LIFT = 12;

    private final Random random;
    private int length = 1, tick, backLength;
    private double ramp = 1, bend = 1, lift, up;

    public Flick(Random random) {
        this.random = random;
    }

    /** Decides how long the next turn takes. One tick stays one tick, longer ones sometimes take one more. */
    public void roll(int ticks) {
        length = ticks > 1 && random.nextInt(4) == 0 ? ticks + 1 : ticks;
    }

    /** Ticks until the whole turn is made. */
    public int length() {
        return length;
    }

    /** @param curve how far it strays, 1 is natural */
    public void start(double curve) {
        tick = backLength = 0;
        ramp = randomRamp();
        bend = Math.exp(random.nextGaussian() * 0.25);
        lift = random.nextGaussian() * 0.05 * curve;
    }

    /** Not too far down, because then most of the turn would come in the first tick. */
    private double randomRamp() {
        return Math.max(0.75, Math.exp(random.nextGaussian() * 0.2));
    }

    public boolean isThere() {
        return tick >= length;
    }

    /** With one tick there is nothing to spread, and {@link #isTurningBack} stays false. */
    public void turnBack(int ticks) {
        backLength = ticks;
        tick = 0;
        ramp = randomRamp();
    }

    public boolean isTurningBack() {
        return backLength > 0 && tick < backLength - 1;
    }

    /** Goes on by a tick and returns the share of the turn that is made then. */
    public double next() {
        tick++;
        double t = Math.min(1, tick / (double) (backLength > 0 ? backLength : length));
        double share = HumanAim.ease(Math.pow(t, ramp));
        up = HumanAim.ease(Math.pow(t, ramp * bend));
        if (backLength == 0) return share;
        up = 1 - up;
        return 1 - share;
    }

    /** Degrees it is off up or down in this tick. */
    public double pitch(double turn) {
        return lift(turn) * up;
    }

    /** The same at the end of the turn. */
    public double lift(double turn) {
        return Math.max(-MOST_LIFT, Math.min(MOST_LIFT, Math.abs(turn) * lift));
    }

    public void stop() {
        tick = backLength = 0;
    }
}
