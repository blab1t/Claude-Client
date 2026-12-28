package dev.claudeclient.util;

import org.junit.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SneakTimingTest {
    private static int[] count(double min, double max, double chance, double minLinger, double maxLinger) {
        SneakTiming timing = new SneakTiming(new Random(4));
        int[] counts = new int[30];
        for (int i = 0; i < 10000; i++) counts[timing.next(min, max, chance, minLinger, maxLinger)]++;
        return counts;
    }

    @Test
    public void usesManyTimings() {
        int[] counts = count(40, 190, 0, 0, 0);
        System.out.println("sneak: ticks " + Arrays.toString(Arrays.copyOf(counts, 8)));
        for (int count : counts) assertTrue("always the same: " + count, count < 4500);
        for (int ticks = 1; ticks <= 3; ticks++) assertTrue(counts[ticks] > 1000);
        for (int ticks = 5; ticks < counts.length; ticks++) assertEquals(0, counts[ticks]);
    }

    @Test
    public void lingersOnlyAsLongAsAllowed() {
        int[] counts = count(100, 100, 100, 50, 150);
        for (int ticks = 0; ticks < counts.length; ticks++) {
            if (ticks < 3 || ticks > 5) assertEquals(ticks + " ticks", 0, counts[ticks]);
        }
        assertTrue(counts[4] > 0);
        // The sliders may be the wrong way around.
        assertEquals(0, count(190, 40, 0, 0, 0)[5]);
    }
}
