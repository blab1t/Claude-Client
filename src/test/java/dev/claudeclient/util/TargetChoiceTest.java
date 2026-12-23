package dev.claudeclient.util;

import dev.claudeclient.util.TargetChoice.Enemy;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TargetChoiceTest {
    private final TargetChoice<String> choice = new TargetChoice<>(new Random(1));

    private static Enemy<String> enemy(String who, double angle, double distance, double health, double armor, boolean open) {
        return new Enemy<>(who, angle, distance, health, armor, open);
    }

    @Test
    public void goesByWhatIsSet() {
        List<Enemy<String>> enemies = Arrays.asList(enemy("ahead", 3, 2.9, 20, 0.6, true), enemy("close", 40, 1, 18, 0.8, true),
                enemy("hurt", 60, 2.5, 6, 0.8, true), enemy("bare", 70, 2, 14, 0, true));
        assertEquals("ahead", choice.choose("Angle", enemies, null, 0));
        assertEquals("close", choice.choose("Distance", enemies, null, 0));
        assertEquals("hurt", choice.choose("Health", enemies, null, 0));
        assertEquals("bare", choice.choose("Armor", enemies, null, 0));
        // 6 health points behind 80 % armor last longer than 14 without any.
        assertEquals("bare", choice.choose("Smart", enemies, null, 0));
        assertNull(choice.choose("Smart", Arrays.<Enemy<String>>asList(), "gone", 0));
    }

    /** Two enemies: one has two hits left, the other one stands in the way. */
    @Test
    public void smartFightsTheOneInTheWayUntilTheWeakOneIsInReach() {
        List<Enemy<String>> blocked = Arrays.asList(enemy("weak", 5, 3.4, 5, 0.6, false), enemy("strong", 8, 2.2, 20, 0.6, true));
        List<Enemy<String>> free = Arrays.asList(enemy("weak", 5, 2.8, 5, 0.6, true), enemy("strong", 30, 2.2, 14, 0.6, true));
        String target = choice.choose("Smart", blocked, "weak", 1000);
        assertEquals("strong", target);
        // Not in the very same moment, that would look like a machine.
        assertEquals("strong", choice.choose("Smart", free, target, 1100));
        target = choice.choose("Smart", free, target, 1700);
        assertEquals("weak", target);
        assertEquals("strong", choice.choose("Smart", blocked, target, 2400));
        // Nobody left to finish: the strong one it is.
        assertEquals("strong", choice.choose("Smart", blocked.subList(1, 2), "weak", 2401));
    }

    @Test
    public void doesNotGoBackAndForth() {
        for (String by : new String[]{"Angle", "Distance", "Health", "Armor", "Smart"}) {
            Random random = new Random(7);
            String target = null;
            int changes = 0;
            for (int now = 0; now < 60000; now += 50) {
                // Two people who are as good as equal.
                String next = choice.choose(by, Arrays.asList(
                        enemy("a", 20 + random.nextGaussian(), 2.5 + random.nextGaussian() * 0.05, 12 + random.nextGaussian() * 0.4, 0.6, true),
                        enemy("b", 20 + random.nextGaussian(), 2.5 + random.nextGaussian() * 0.05, 12 + random.nextGaussian() * 0.4, 0.6, true)), target, now);
                if (target != null && !next.equals(target)) changes++;
                target = next;
            }
            assertTrue(by + " changed " + changes + " times in a minute", changes < 6);
        }
    }
}
