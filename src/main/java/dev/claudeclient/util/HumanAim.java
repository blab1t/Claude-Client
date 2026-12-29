package dev.claudeclient.util;

import java.util.Random;

/**
 * Moves aim onto a point the way a hand does. A hand does not glide onto a target: it notices late, turns in
 * separate pushes that start and end slowly, lands a bit off, sometimes too far, and corrects with smaller pushes.
 */
public final class HumanAim {
    /** Degrees per second. Goals that are faster than this jumped there. */
    private static final double JUMP = 1200;

    /** From 1 to 15. Higher means shorter pushes, and above 10 also shorter breaks between them. */
    public double speed = 5;
    /** Share of the distance a normal push covers. */
    public double strength = 0.6;
    /** Milliseconds until something new is noticed, also when the goal changes its direction. */
    public double reaction = 130;
    /** Share of the pushes that go too far, and how far on average, as a share of the distance. */
    public double overaimChance = 0.2, overaimBy = 0.15;
    /** Same for flicks, which are turns of about this many degrees or more. */
    public double flickFrom = 30, flickChance = 0.2, flickBy = 0.15;
    /** Trembling of the hand. 1 is natural. */
    public double shake = 0.5;
    /** How far a push strays from the straight line. 1 is natural. */
    public double curve = 1;
    /** From 0 to 1. Higher means that pushes start slower and are fastest later. */
    public double slowStart = 0.5;
    /** Share of the way up or down that gets covered. Straying from the line is not part of that way. */
    public double vertical = 1;

    /** The turn the last {@link #move} decided on, in degrees. */
    public double yaw, pitch;

    private final Random random;
    private double last, awake;
    private double goalYaw, goalPitch;
    /** How fast the goal seems to move, in degrees per second. Lags behind like an eye does, not always equally. */
    private double followYaw, followPitch;
    private double attention = 1;

    private boolean pushing, overaims;
    private double start, duration, ramp, bend, pushYaw, pushPitch, doneYaw, donePitch;
    /** How far this push strays to one side, and to both sides one after the other, as shares of its length. */
    private double arc, wave, strayed;
    private double nextPush;

    public HumanAim(Random random) {
        this.random = random;
    }

    /** Something new to aim at. Forgets the old motion and takes a moment to react. */
    public void notice(double now) {
        forget();
        awake = nextPush = now + reaction * (0.7 + 0.6 * random.nextDouble());
    }

    /** The next goal has nothing to do with the last one. */
    void forget() {
        pushing = false;
        followYaw = followPitch = 0;
        last = 0;
    }

    /**
     * Decides on the turn for the time since the last call.
     *
     * @param now     milliseconds
     * @param resting true while the aim is good enough, so that no new push starts
     */
    public void move(double now, double lookYaw, double lookPitch, double toYaw, double toPitch, boolean resting) {
        double seconds = last == 0 ? 0 : Math.min(0.1, (now - last) / 1000);
        last = now;
        watch(seconds, toYaw, toPitch);
        yaw = pitch = 0;
        double leftYaw = wrap(toYaw - lookYaw), leftPitch = toPitch - lookPitch;
        double distance = Math.hypot(leftYaw, leftPitch);
        if (!pushing && !resting && now >= nextPush && distance > 0.4) startPush(now, leftYaw, leftPitch, distance);
        if (pushing) push(now, distance);
        if (resting || now < awake) return;
        yaw += followYaw * seconds * strength * 0.8;
        pitch += followPitch * seconds * strength * 0.8 * vertical;
        // Fast movements are less exact than slow ones.
        double tremble = seconds == 0 ? 0 : shake * Math.sqrt(seconds) * (0.25 + 0.01 * Math.hypot(yaw, pitch) / seconds);
        yaw += random.nextGaussian() * tremble;
        pitch += random.nextGaussian() * tremble * 0.7 * vertical;
    }

    private void watch(double seconds, double toYaw, double toPitch) {
        double byYaw = wrap(toYaw - goalYaw), byPitch = toPitch - goalPitch;
        goalYaw = toYaw;
        goalPitch = toPitch;
        if (seconds == 0 || Math.hypot(byYaw, byPitch) > JUMP * seconds) return;
        double blend = 1 - Math.exp(-seconds / ((0.03 + reaction * 0.0007) * attention));
        followYaw += (byYaw / seconds - followYaw) * blend;
        followPitch += (byPitch / seconds - followPitch) * blend;
    }

    private void startPush(double now, double leftYaw, double leftPitch, double distance) {
        pushing = true;
        start = now;
        // Mostly about the same, now and then clearly later.
        attention = Math.exp(random.nextGaussian() * 0.5);
        // No exact limit, or turns just above it would look different from those just below.
        boolean flick = distance > flickFrom * (0.8 + 0.4 * random.nextDouble());
        overaims = distance > 3 && random.nextDouble() < (flick ? flickChance : overaimChance);
        // Nobody goes twice as far too far just because the turn was twice as long, so it stops growing at 60 degrees.
        double tooFar = flick ? flickBy * Math.min(1, 60 / distance) : overaimBy;
        double share = overaims ? 1 + tooFar * (0.5 + random.nextDouble())
                : strength * Math.max(0.7, Math.min(1.04, 0.93 + random.nextGaussian() * 0.06));
        // A flick that goes too far also ends more above or below.
        double slant = random.nextGaussian() * (flick && overaims ? 0.05 + tooFar * 0.3 : 0.05);
        pushYaw = (leftYaw - leftPitch * slant) * share;
        pushPitch = (leftPitch + leftYaw * slant) * share;
        // Longer turns take more time, but far less than proportionally (Fitts's law).
        duration = (70 + 40 * Math.log(1 + distance / 2) / Math.log(2)) * Math.pow(2, (5 - Math.min(10, speed)) / 3) * hurry() * Math.exp(random.nextGaussian() * 0.15);
        // Up-down runs a little ahead of or behind left-right, which makes the path a curve.
        bend = Math.exp(random.nextGaussian() * 0.12);
        // No two pushes speed up the same way.
        ramp = Math.exp((slowStart - 0.5) * 0.8 + random.nextGaussian() * 0.12);
        arc = random.nextGaussian() * 0.06 * curve;
        wave = random.nextGaussian() * 0.03 * curve;
        doneYaw = donePitch = strayed = 0;
    }

    private void push(double now, double distance) {
        double t = Math.min(1, (now - start) / duration);
        double shareYaw = ease(Math.pow(t, ramp)), sharePitch = ease(Math.pow(t, ramp * bend));
        // The player's own mouse helps along, so the rest of the push can have become too much.
        double left = Math.hypot(pushYaw * (1 - doneYaw), pushPitch * (1 - donePitch));
        double damp = overaims || left <= distance ? 1 : distance / left;
        yaw = pushYaw * (shareYaw - doneYaw) * damp;
        pitch = pushPitch * (sharePitch - donePitch) * damp * vertical;
        // Straight across the push, and back on the line at its end. A turn to the side strays up and down.
        double hump = 16 * t * t * (1 - t) * (1 - t), stray = hump * (arc + wave * (2 - 4 * t));
        yaw -= pushPitch * (stray - strayed);
        pitch += pushYaw * (stray - strayed);
        strayed = stray;
        doneYaw = shareYaw;
        donePitch = sharePitch;
        if (t < 1) return;
        pushing = false;
        nextPush = now + ((overaims ? reaction : 30) + random.nextDouble() * 70) * hurry();
    }

    /** Speeds above 10 shorten everything a little. At 15 it takes half as long as at 10. */
    private double hurry() {
        return Math.pow(2, Math.min(0, 10 - speed) / 5);
    }

    /** Slow at both ends and fast in the middle, the profile measured for human reaching (minimum jerk). */
    static double ease(double t) {
        return t * t * t * (10 - 15 * t + 6 * t * t);
    }

    private static double wrap(double degrees) {
        return Math.IEEEremainder(degrees, 360);
    }
}
