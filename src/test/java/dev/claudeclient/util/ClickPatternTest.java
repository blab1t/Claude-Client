package dev.claudeclient.util;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ClickPatternTest {
    private static double[] sample(ClickPattern pattern, ClickPattern.Style style, double cps, double randomness, double stamina) {
        double[] delays = new double[20000];
        for (int i = 0; i < delays.length; i++) delays[i] = pattern.next(style, cps, randomness, stamina);
        return delays;
    }

    private static double mean(double[] values) {
        double sum = 0;
        for (double value : values) sum += value;
        return sum / values.length;
    }

    @Test
    public void everyStyleKeepsItsAverageButVaries() {
        for (ClickPattern.Style style : ClickPattern.Style.values()) {
            double[] delays = sample(new ClickPattern(new Random(5)), style, 12, 1, 0);
            double mean = mean(delays), variance = 0;
            for (double delay : delays) variance += (delay - mean) * (delay - mean);
            double relativeSpread = Math.sqrt(variance / delays.length) / mean;
            System.out.printf("%s: %.1f cps, spread %.2f%n", style, 1000 / mean, relativeSpread);
            assertEquals(style + " cps", 12, 1000 / mean, 1.5);
            assertTrue(style + " is too regular", relativeSpread > 0.15);
        }
    }

    @Test
    public void tiresAndRecovers() {
        ClickPattern pattern = new ClickPattern(new Random(5));
        double[] rested = sample(new ClickPattern(new Random(5)), ClickPattern.Style.SINGLE, 10, 1, 0);
        double[] tired = sample(pattern, ClickPattern.Style.SINGLE, 10, 1, 20);
        assertTrue(mean(tired) > mean(rested) * 1.2);
        assertTrue(pattern.getFatigue() > 0.9);
        pattern.rest(60000, 20);
        assertTrue(pattern.getFatigue() < 0.05);
    }
}
