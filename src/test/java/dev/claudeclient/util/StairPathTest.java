package dev.claudeclient.util;

import net.minecraft.util.AxisAlignedBB;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StairPathTest {
    /** Stairs along +z that start at z = 2 and go up by one block per block. */
    private static StairPath path(boolean stairs, double z) {
        List<AxisAlignedBB> blocks = new ArrayList<>();
        blocks.add(new AxisAlignedBB(-5, -1, -5, 5, 0, 30));
        for (int i = 0; stairs && i < 20; i++) {
            blocks.add(new AxisAlignedBB(-5, i - 1, 2 + i, 5, i + 0.5, 3 + i));
            blocks.add(new AxisAlignedBB(-5, i + 0.5, 2.5 + i, 5, i + 1, 3 + i));
        }
        return new StairPath(blocks, new AxisAlignedBB(-0.3, 0, z - 0.3, 0.3, 1.8, z + 0.3), new double[]{0, -0.0784, 0.15},
                new double[]{0, 1}, new double[]{0, 1}, 0.13, 0.42, true);
    }

    @Test
    public void onlyStairsLeadUp() {
        assertTrue(path(true, 1.5).leadsUp(0.4, 6));
        assertFalse(path(false, 1.5).leadsUp(0.4, 6));
    }

    @Test
    public void jumpsOnlyWhenItStepsUpInTheSameTick() {
        // A jump goes 0.48 blocks ahead, the stairs start at 2 and the player is 0.3 wide.
        assertTrue(path(true, 1.6).shouldJump());
        assertFalse(path(true, 1.1).shouldJump());
        assertFalse(path(false, 1.6).shouldJump());
    }
}
