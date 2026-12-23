package dev.claudeclient.util;

import java.util.Random;

/**
 * Keeps someone walking where their own screen faces while the server's view points elsewhere. Walking follows the
 * server's view and only knows eight directions, so most steps lead a bit off the way. This copies vanilla's movement
 * to know how far off, and picks the keys that lead back.
 */
public final class Steering {
    /** Blocks per tick that a sprint jump adds straight ahead of the server's view. */
    private static final double JUMP = 0.2;
    /** How many blocks further off the way are worth keeping the sprint for. */
    private static final double SPRINT = 0.35;
    /** Ticks' worth of speed that still count in the air. Landing ends the slide. */
    private static final double FLIGHT = 5;

    /** Blocks per tick that one step adds, and the share of the speed that is left after a tick. */
    public double push = 0.13, friction = 0.546;
    public boolean sprinting;
    /** Whether a jump starts in this tick that is a sprint jump with W pressed. */
    public boolean jumping;
    /** About how many blocks it may be off before it leads back. Small steps to the side all the time look odd. */
    public double tolerance = 0.1;

    private final Random random;
    /** Blocks to the right of the own way, and how many more with every tick. */
    private double off, drift;
    private double way, looseness = 1;
    /** The side it is leading back from: -1 left, 1 right, 0 none. */
    private int from;
    private boolean wasBehind;

    public Steering(Random random) {
        this.random = random;
    }

    public void reset() {
        off = drift = 0;
        from = 0;
        wasBehind = false;
    }

    /** Whether the player is as good as on their way. */
    public boolean isDone() {
        return from == 0 && Math.abs(off) < 0.01 && Math.abs(drift) < 0.001;
    }

    /** A tick without any key. */
    public void slide() {
        off += drift;
        drift *= friction;
    }

    /**
     * Picks the keys for this tick.
     *
     * @param yaw  where the own screen faces
     * @param keys where the pressed keys lead from there, in degrees to the right
     * @param turn how far the server's view is turned to the right of the own one
     * @return the direction to press in steps of 45 degrees to the right: 0 is W, 1 is W and D, 2 is D, -1 is W and A
     */
    public int next(double yaw, double keys, double turn) {
        // Whoever changes direction is not off to the side anymore, but ahead or behind. That does not matter.
        double bend = Math.cos(Math.toRadians(yaw + keys - way));
        off *= bend;
        drift *= bend;
        way = yaw + keys;

        double wanted = Math.IEEEremainder(keys - turn, 360);
        int nearest = (int) Math.round(wanted / 45), best = nearest;
        double end = end(nearest, wanted, keys);
        if (from == 0 && Math.abs(end) > tolerance * looseness) {
            from = end > 0 ? 1 : -1;
            looseness = 0.7 + 0.6 * random.nextDouble();
        } else if (end * from < 0.02) {
            from = 0;
        }
        boolean behind = sprinting && Math.abs(nearest) > 1;
        if (from != 0 || behind) best = lead(wanted, keys, behind && wasBehind);
        wasBehind = behind;
        drift += side(best, wanted, keys);
        slide();
        return best;
    }

    /** The keys that lead closest to the way, without walking back more than needed. */
    private int lead(double wanted, double keys, boolean free) {
        int best = 0;
        double least = Double.MAX_VALUE, limit = SPRINT + tolerance * looseness;
        // Without W the sprint ends, and the sprint is what gives a hit its knockback. A flick only takes one tick.
        for (int key : new int[]{0, 1, -1, 2, -2, 3, -3, 4}) {
            if (sprinting && !free && Math.abs(key) > 1 && Math.abs(end(best, wanted, keys)) <= limit) break;
            double cost = Math.abs(end(key, wanted, keys)) + 0.6 * push * (1 - Math.cos(Math.toRadians(key * 45 - wanted)));
            if (cost >= least) continue;
            least = cost;
            best = key;
        }
        return best;
    }

    /** How far off the way the player would end up with these keys in this tick, and none that lead aside after it. */
    private double end(int key, double wanted, double keys) {
        double ticks = jumping ? 1 + friction * FLIGHT : Math.min(FLIGHT, 1 / (1 - friction));
        return off + (drift + side(key, wanted, keys)) * ticks;
    }

    /** What these keys add to the speed to the right. */
    private double side(int key, double wanted, double keys) {
        double side = push * Math.sin(Math.toRadians(key * 45 - wanted));
        // Without the turn, the jump would have gone where the own screen faces.
        if (jumping) side += JUMP * ((Math.abs(key) > 1 ? 0 : -Math.sin(Math.toRadians(wanted))) + Math.sin(Math.toRadians(keys)));
        return side;
    }
}
