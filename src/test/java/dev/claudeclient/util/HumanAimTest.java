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
