package dev.claudeclient.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The attacker stands 3 blocks behind the target and looks along positive z, which is yaw 0. Positive yaw is right. */
public class KnockbackTest {
    private static Knockback hit(String[] map, double x, int level) {
        // The first line is the farthest one. The target stands in the middle line, the attacker below it.
        return new Knockback(new Knockback.Ground() {
            private char at(int column, int z) {
                int row = map.length / 2 - z, letter = map[0].length() / 2 - column;
                return row < 0 || row >= map.length || letter < 0 || letter >= map[0].length() ? ' ' : map[row].charAt(letter);
            }

            @Override
            public boolean isVoid(int column, int z) {
                return at(column, z) == ' ';
            }

            @Override
            public boolean isWall(int column, int z) {
                return at(column, z) == '#';
            }
        }, x, 0.5, x, -2.5, level);
    }

    private static String[] rows(String row) {
        String[] map = new String[41];
        java.util.Arrays.fill(map, row);
        return map;
    }

    @Test
    public void straightBridgesAreLeftSideways() {
        for (String bridge : new String[]{"  .  ", " ... ", "  .....  ", "  .........  "}) {
            for (int level = 1; level <= 3; level++) {
                assertEquals(bridge + level, 90, hit(rows(bridge), 0.5, level).bestTurn(0, 180, 1), 0.5);
                assertEquals(bridge + level, -90, hit(rows(bridge), 0.5, level).bestTurn(0, 180, -1), 0.5);
            }
        }
        // Looking a bit to the side, the turn makes up for it.
        assertEquals(77, hit(rows(" ... "), 0.5, 1).bestTurn(13, 180, 1), 0.5);
    }

    @Test
    public void theCloserEdgeWins() {
        // Smaller x is further right.
        assertEquals(90, hit(rows(" ... "), 0.1, 1).bestTurn(0, 180, -1), 0.5);
        assertEquals(-90, hit(rows(" ... "), 0.9, 1).bestTurn(0, 180, 1), 0.5);
    }

    @Test
    public void wallsAreAvoided() {
        assertEquals(-90, hit(rows("  ...# "), 0.3, 1).bestTurn(0, 180, 1), 0.5);
    }

    @Test
    public void noTurnWhenItDoesNotHelp() {
        String[] end = new String[41];
        java.util.Arrays.fill(end, 0, 20, "     ");
        java.util.Arrays.fill(end, 20, 41, " ... ");
        assertEquals(0, hit(end, 0.5, 1).bestTurn(0, 180, 1), 0);
        assertEquals(0, hit(rows(" . "), 0.5, 1).bestTurn(90, 180, 1), 0);
    }

    @Test
    public void staysWithinTheLimit() {
        assertEquals(40, hit(rows(" ... "), 0.5, 1).bestTurn(0, 40, 1), 0.01);
    }

    @Test
    public void knowsHowFarTheVoidIs() {
        assertEquals(1.5, hit(rows(" ... "), 0.5, 1).distanceToVoid(), 0.01);
        StringBuilder wide = new StringBuilder();
        for (int i = 0; i < 61; i++) wide.append('.');
        assertTrue(hit(rows(wide.toString()), 0.5, 1).distanceToVoid() > 12);
        assertEquals(0, hit(rows(wide.toString()), 0.5, 1).bestTurn(0, 180, 1), 0);
    }
}
