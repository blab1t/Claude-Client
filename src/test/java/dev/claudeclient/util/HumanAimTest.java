package dev.claudeclient.util;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HumanAimTest {
    private static final double FRAME = 1000 / 120.0;

    private static HumanAim aim(int seed) {
        HumanAim aim = new HumanAim(new Random(seed));
        aim.strength = 1;
        return aim;
    }

    @Test
    public void reachesATargetInHumanTimeAndSometimesOveraims() {
        int overaimed = 0, runs = 400;
        double total = 0, fastest = Double.MAX_VALUE, slowest = 0;
        for (int seed = 0; seed < runs; seed++) {
            HumanAim aim = aim(seed);
            double now = 1000, yaw = 0, pitch = 0, furthest = 0, arrived = 0;
            aim.notice(now);
            while (now < 4000) {
                aim.move(now, yaw, pitch, 30, 8, false);
                yaw += aim.yaw;
                pitch += aim.pitch;
                furthest = Math.max(furthest, yaw);
                if (arrived == 0 && Math.abs(yaw - 30) < 2 && Math.abs(pitch - 8) < 2) arrived = now - 1000;
                now += FRAME;
            }
            assertEquals("seed " + seed, 30, yaw, 1.5);
            assertEquals("seed " + seed, 8, pitch, 1.5);
            if (furthest > 31.5) overaimed++;
            total += arrived;
            fastest = Math.min(fastest, arrived);
            slowest = Math.max(slowest, arrived);
        }
        System.out.printf("aim: %.0f ms on average, %.0f to %.0f, overaims %.0f%%%n", total / runs, fastest, slowest, 100.0 * overaimed / runs);
        assertTrue("superhuman: " + fastest, fastest > 150);
        assertEquals(350, total / runs, 120);
        assertEquals(0.2, overaimed / (double) runs, 0.08);
    }

    @Test
    public void startsAndEndsSlowly() {
        HumanAim aim = aim(3);
        aim.overaimChance = aim.shake = aim.reaction = 0;
        double now = 1000, yaw = 0, fastest = 0, atStart = -1;
        aim.notice(now);
        for (int i = 0; i < 60; i++, now += FRAME) {
            aim.move(now, yaw, 0, 40, 0, false);
            yaw += aim.yaw;
            fastest = Math.max(fastest, aim.yaw);
            if (atStart < 0 && aim.yaw > 0) atStart = aim.yaw;
        }
        assertTrue(atStart + " of " + fastest, atStart < fastest / 5);
    }

    @Test
    public void followsAMovingTarget() {
        HumanAim aim = aim(9);
        double now = 1000, yaw = 0, error = 0;
        int samples = 0;
        aim.notice(now);
        for (int i = 0; i < 1200; i++, now += FRAME) {
            // Someone strafing left and right in front of the player.
            double target = 20 * Math.sin(i * FRAME / 1000 * 3);
            aim.move(now, yaw, 0, target, 0, false);
            yaw += aim.yaw;
            if (i < 120) continue;
            error += Math.abs(target - yaw);
            samples++;
        }
        System.out.printf("aim: %.1f degrees off a moving target on average%n", error / samples);
        assertTrue("too perfect: " + error / samples, error / samples > 0.5);
        assertTrue("loses the target: " + error / samples, error / samples < 7);
    }

    /** A turn straight to the side, without trembling. Returns the furthest it strayed up or down, and the time it took. */
    private static double[] sideways(HumanAim aim) {
        aim.shake = aim.overaimChance = aim.reaction = 0;
        double now = 1000, yaw = 0, pitch = 0, strayed = 0, arrived = 0;
        aim.notice(now);
        for (int i = 0; i < 240; i++, now += FRAME) {
            aim.move(now, yaw, pitch, 30, 0, false);
            yaw += aim.yaw;
            pitch += aim.pitch;
            if (Math.abs(pitch) > Math.abs(strayed)) strayed = pitch;
            if (arrived == 0 && Math.abs(yaw - 30) < 2) arrived = now - 1000;
        }
        assertEquals(30, yaw, 1);
        assertEquals(0, pitch, 1);
        return new double[]{strayed, arrived};
    }

    @Test
    public void straysUpAndDownDifferentlyEveryTime() {
        int up = 0, down = 0, runs = 300;
        double total = 0;
        for (int seed = 0; seed < runs; seed++) {
            double strayed = sideways(aim(seed))[0];
            if (strayed < -0.3) up++;
            if (strayed > 0.3) down++;
            total += Math.abs(strayed);
        }
        System.out.printf("aim: strays %.1f degrees on a turn of 30, %d up and %d down of %d%n", total / runs, up, down, runs);
        assertTrue(up > runs / 4 && down > runs / 4);
        assertTrue("not a curve but a detour: " + total / runs, total / runs < 4);
        double straight = 0;
        for (int seed = 0; seed < runs; seed++) {
            HumanAim aim = aim(seed);
            aim.curve = 0;
            straight += Math.abs(sideways(aim)[0]);
        }
        // Not 0, because pushes land a bit off either way.
        assertTrue(straight / runs + " without a curve", straight < total * 0.8);
    }

    @Test
    public void higherSpeedsAreFaster() {
        double[] speeds = {5, 10, 15}, times = new double[3];
        for (int i = 0; i < speeds.length; i++) {
            for (int seed = 0; seed < 100; seed++) {
                HumanAim aim = aim(seed);
                aim.speed = speeds[i];
                times[i] += sideways(aim)[1] / 100;
            }
        }
        System.out.printf("aim: 30 degrees take %.0f, %.0f and %.0f ms at speed 5, 10 and 15%n", times[0], times[1], times[2]);
        assertTrue(times[0] > times[1] && times[1] > times[2]);
    }

    /** How far a turn goes too far on average, and how often, with flicks that always or never do. */
    private static double tooFar(double turn, double flickChance) {
        double total = 0;
        for (int seed = 0; seed < 300; seed++) {
            HumanAim aim = aim(seed);
            aim.overaimChance = aim.reaction = aim.shake = 0;
            aim.flickChance = flickChance;
            aim.flickBy = 0.25;
            double now = 1000, yaw = 0, furthest = 0;
            aim.notice(now);
            for (int i = 0; i < 360; i++, now += FRAME) {
                aim.move(now, yaw, 0, turn, 0, false);
                yaw += aim.yaw;
                furthest = Math.max(furthest, yaw);
            }
            assertEquals("corrects it", turn, yaw, 1.5);
            total += Math.max(0, furthest - turn);
        }
        return total / 300;
    }

    @Test
    public void onlyFlicksOveraimMore() {
        double small = tooFar(15, 1), never = tooFar(60, 0), flick = tooFar(60, 1), huge = tooFar(150, 1);
        System.out.printf("aim: too far by %.1f at 15 degrees, %.1f at 60, %.1f at 150, %.1f without flick overaim%n", small, flick, huge, never);
        assertTrue(small < 1 && never < 3);
        assertEquals(15, flick, 3);
        assertEquals("does not keep growing", flick, huge, 4);
    }

    @Test
    public void rests() {
        HumanAim aim = aim(1);
        aim.notice(1000);
        for (double now = 1000; now < 3000; now += FRAME) {
            aim.move(now, 0, 0, 5, 0, true);
            assertEquals(0, aim.yaw, 0);
        }
    }
}
