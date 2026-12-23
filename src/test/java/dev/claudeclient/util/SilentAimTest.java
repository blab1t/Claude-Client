package dev.claudeclient.util;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SilentAimTest {
    /** Half of someone's width, in degrees from 2.8 blocks away. */
    private static final double HALF = Math.toDegrees(Math.atan(0.3 / 2.8));

    @Test
    public void hitsAnEnemyThePlayerCannotKeepUpWith() {
        int own = 0, silent = 0, ticks = 0;
        for (int seed = 0; seed < 100; seed++) {
            Random random = new Random(seed);
            HumanAim aim = new HumanAim(new Random(seed + 1000));
            aim.strength = 1;
            aim.reaction = 50;
            SilentAim view = new SilentAim(aim);
            double now = 1000, noise = 0;
            aim.notice(now);
            for (int i = 0; i < 200; i++, now += 50) {
                // The enemy strafes. The player follows a quarter of a second late and not very exactly.
                double enemy = 25 * Math.sin(i * 0.15), real = 25 * Math.sin(i * 0.15 - 0.75) + noise;
                noise += random.nextGaussian() * 3 - noise * 0.12;
                view.look(real, 5);
                aim.move(now, view.yaw(), view.pitch(), enemy, 6, false);
                view.turn();
                own += Math.abs(real - enemy) < HALF ? 1 : 0;
                silent += Math.abs(view.yaw() - enemy) < HALF ? 1 : 0;
                ticks++;
            }
        }
        System.out.printf("silent aim: on the enemy %d%% of the time, the own view %d%%%n", 100 * silent / ticks, 100 * own / ticks);
        assertTrue("barely helps: " + silent, silent > 0.7 * ticks);
        assertTrue("inhuman: " + silent, silent < 0.97 * ticks);
    }

    @Test
    public void givesTheViewBackQuickly() {
        for (int seed = 0; seed < 100; seed++) {
            HumanAim aim = new HumanAim(new Random(seed));
            aim.strength = 1;
            SilentAim view = new SilentAim(aim);
            double now = 1000, real = 0;
            aim.notice(now);
            for (int i = 0; i < 20; i++, now += 50) {
                view.look(real, 0);
                aim.move(now, view.yaw(), view.pitch(), 25, 0, false);
                view.turn();
            }
            // Turning away fast. The own mouse has to count in full again.
            double before = view.offYaw();
            view.look(real += 20, 0);
            assertEquals(before - 20, view.offYaw(), 0.001);
            view.giveBack(now);
            for (int i = 0; i < 8; i++) {
                double off = view.offYaw();
                view.look(real += 20, 0);
                assertEquals(off, view.offYaw(), 0.001);
                view.giveBack(now += 50);
            }
            assertEquals("seed " + seed, 0, view.offYaw(), 1.5);
        }
    }
}
