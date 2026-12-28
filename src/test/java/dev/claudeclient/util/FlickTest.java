package dev.claudeclient.util;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FlickTest {
    @Test
    public void speedsUpAndArrives() {
        Flick flick = new Flick(new Random(1));
        for (int run = 0; run < 1000; run++) {
            int ticks = 1 + run % 5;
            flick.roll(ticks);
            assertTrue(flick.length() == ticks || ticks > 1 && flick.length() == ticks + 1);
            flick.start(1);
            double share = 0;
            for (int i = 0; i < flick.length(); i++) {
                assertFalse(flick.isThere());
                double next = flick.next();
                assertTrue(next > share);
                if (i == 0 && flick.length() > 2) assertTrue("starts at once: " + next, next < 0.5);
                share = next;
            }
            assertTrue(flick.isThere());
            assertEquals(1, share, 1e-9);
            assertEquals(flick.lift(90), flick.pitch(90), 1e-9);
            assertTrue(Math.abs(flick.lift(180)) <= 12);

            int back = 1 + run % 4, needed = 0;
            flick.turnBack(back);
            for (; flick.isTurningBack(); needed++) {
                double next = flick.next();
                assertTrue(next > 0 && next < share);
                share = next;
            }
            assertEquals(back - 1, needed);
        }
    }
}
