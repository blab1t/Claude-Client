package dev.claudeclient.util;

import java.util.List;
import java.util.Random;

/** Decides whom to fight, and sticks to it for a moment like a person does. */
public final class TargetChoice<T> {
    /** An enemy the way the player sees them. */
    public static final class Enemy<T> {
        final T who;
        final double angle, distance, health, armor;
        final boolean open;

        /**
         * @param angle    degrees from the crosshair
         * @param distance blocks to the closest point of the body
         * @param health   health points, golden hearts included
         * @param armor    share of every hit that the armor stops
         * @param open     whether a hit would reach them now: close enough, and nobody stands in the way
         */
        public Enemy(T who, double angle, double distance, double health, double armor, boolean open) {
            this.who = who;
            this.angle = angle;
            this.distance = distance;
            this.health = health;
            this.armor = armor;
            this.open = open;
        }
    }

    private final Random random;
    /** Milliseconds until which it does not change its mind. */
    private double decidedUntil;

    public TargetChoice(Random random) {
        this.random = random;
    }

    /** @param by Angle, Distance, Health, Armor or Smart */
    public T choose(String by, List<Enemy<T>> enemies, T current, double now) {
        Enemy<T> best = null;
        boolean stillThere = false;
        double least = Double.MAX_VALUE;
        for (Enemy<T> enemy : enemies) {
            stillThere |= enemy.who == current;
            double score = score(by, enemy, enemy.who == current);
            if (score >= least) continue;
            least = score;
            best = enemy;
        }
        if (best == null) return null;
        if (stillThere && (best.who == current || now < decidedUntil)) return current;
        decidedUntil = now + 250 + random.nextDouble() * 400;
        return best.who;
    }

    /** Lower is better. The current enemy has a small advantage, so that it does not go back and forth between two. */
    private static double score(String by, Enemy<?> enemy, boolean current) {
        switch (by) {
            case "Distance":
                return enemy.distance - (current ? 0.4 : 0);
            case "Health":
                return enemy.health * (current ? 0.85 : 1);
            case "Armor":
                return enemy.armor * 100 + enemy.health * 0.1 - (current ? 1.5 : 0);
            case "Smart":
                // Someone out of reach cannot be killed now, however weak they are. Then the one who is in the way is next.
                double hits = enemy.health / Math.max(0.05, 1 - enemy.armor) * (current ? 0.8 : 1);
                return enemy.open ? hits : 1000 + enemy.distance * 60 + hits;
            default:
                return enemy.angle * (current ? 0.6 : 1);
        }
    }
}
