package dev.claudeclient.util;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SteeringTest {
    /** Someone who runs like in vanilla and holds W, with the own screen facing along z. */
    private static final class Runner {
        final Steering steering;
        double x, z, speedX, speedZ, furthest;
        int inAir, sprintEnds;
        boolean sprinting = true;

        Runner(int seed) {
            steering = new Steering(new Random(seed));
        }

        void tick(double turn, boolean jump) {
            boolean ground = inAir == 0;
            steering.push = (ground ? 0.1 : 0.02) * (sprinting ? 1.3 : 1);
            steering.friction = ground ? 0.546 : 0.91;
            steering.sprinting = sprinting;
            steering.jumping = ground && jump;
            int keys = steering.next(0, 0, turn);
            double push = steering.push;
            if (sprinting && Math.abs(keys) > 1) sprintEnds++;
            sprinting = Math.abs(keys) <= 1;
            // Yaw grows to the right, and x to the left of someone who faces along z.
            double view = Math.toRadians(turn), way = Math.toRadians(turn + keys * 45);
            if (ground && jump) {
                inAir = 12;
                if (sprinting) {
                    speedX += Math.sin(view) * 0.2;
                    speedZ += Math.cos(view) * 0.2;
                }
            }
            speedX += Math.sin(way) * push;
            speedZ += Math.cos(way) * push;
            x += speedX;
            z += speedZ;
            speedX *= steering.friction;
            speedZ *= steering.friction;
            if (inAir > 0) inAir--;
            furthest = Math.max(furthest, Math.abs(x));
        }
    }

    @Test
    public void staysOnTheWayWhileAimingAnywhere() {
        for (int seed = 0; seed < 20; seed++) {
            for (int turn = -180; turn <= 180; turn += 5) {
                Runner runner = new Runner(seed);
                for (int i = 0; i < 200; i++) runner.tick(turn, false);
                assertTrue(turn + " degrees: " + runner.furthest + " off", runner.furthest < 0.45);
                assertTrue(turn + " degrees: only " + runner.z + " far", runner.z > 32);
            }
        }
    }

    @Test
    public void flicksToOneSideDoNotAddUp() {
        for (int turn : new int[]{60, 90, 120, 150, 180, -90}) {
            Runner runner = new Runner(turn);
            for (int i = 0; i < 600; i++) runner.tick(i % 11 == 0 ? turn : i % 11 == 1 ? turn * 0.08 : 0, false);
            assertTrue(turn + " degrees: " + runner.furthest + " off", runner.furthest < 0.35);
            assertEquals("the sprint is what gives the knockback", 0, runner.sprintEnds);
        }
    }

    /** KB Displace turns over a few ticks, and only the last one before the hit goes further than about 50 degrees. */
    @Test
    public void slowFlicksKeepTheSprint() {
        for (int seed = 0; seed < 100; seed++) {
            Random random = new Random(seed);
            for (int turn : new int[]{60, 90, 135, 180, -90}) {
                Runner runner = new Runner(seed);
                Flick flick = new Flick(random);
                for (int hit = 0; hit < 40; hit++) {
                    int ticks = 0;
                    flick.roll(1 + seed % 5);
                    flick.start(1);
                    for (; !flick.isThere(); ticks++) {
                        double share = flick.next();
                        runner.tick(flick.isThere() ? turn : limit(turn * share, random), false);
                    }
                    flick.turnBack(1 + seed % 4);
                    for (; flick.isTurningBack(); ticks++) runner.tick(limit(turn * flick.next(), random), false);
                    // Nobody can get hurt more often than every 10 ticks.
                    for (; ticks < 11; ticks++) runner.tick(0, false);
                }
                assertEquals(turn + " degrees, seed " + seed, 0, runner.sprintEnds);
                assertTrue(turn + " degrees: " + runner.furthest + " off", runner.furthest < 0.45);
            }
        }
    }

    private static double limit(double turn, Random random) {
        double most = 43 + random.nextDouble() * 9;
        return Math.max(-most, Math.min(most, turn));
    }

    @Test
    public void staysOnTheWayWhileJumping() {
        double furthest = 0;
        for (int seed = 0; seed < 50; seed++) {
            Random random = new Random(seed);
            Runner runner = new Runner(seed);
            double turn = 0;
            for (int i = 0; i < 600; i++) {
                // Someone who moves around in front, sometimes to the side.
                turn += random.nextGaussian() * 9 - turn * 0.08;
                runner.tick(turn, true);
            }
            furthest = Math.max(furthest, runner.furthest);
        }
        System.out.printf("steering: at most %.2f blocks off the way while jumping%n", furthest);
        assertTrue(furthest + " off", furthest < 0.6);
    }

    @Test
    public void leavesTheKeysAloneWithoutATurn() {
        Steering steering = new Steering(new Random(1));
        for (double keys = -180; keys <= 180; keys += 45) {
            assertEquals(keys, 45.0 * steering.next(30, keys, 0), 0);
            assertTrue(steering.isDone());
        }
    }
}
