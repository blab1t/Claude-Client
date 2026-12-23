package dev.claudeclient.util;

import net.minecraft.util.Vec3;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BallisticsTest {
    private static Vec3 fly(Ballistics.Shot shot, int ticks) {
        Vec3 position = shot.position, motion = shot.motion;
        for (int i = 0; i < ticks; i++) {
            position = position.add(motion);
            motion = shot.nextMotion(motion);
        }
        return position;
    }

    @Test
    public void fireballsFlyStraight() {
        Vec3 direction = new Vec3(1, -0.4, 2).normalize();
        Ballistics.Shot ball = Ballistics.Shot.fireball(new Vec3(0, 0, 0), new Vec3(0, 0, 0), direction);
        for (int ticks : new int[]{5, 20, 80}) {
            Vec3 at = fly(ball, ticks);
            assertEquals(0, at.normalize().distanceTo(direction), 1e-6);
        }
    }

    @Test
    public void arrowsDrop() {
        Ballistics.Shot arrow = Ballistics.Shot.falling("Arrow", new Vec3(0, 0, 0), new Vec3(3, 0, 0), 0.99, 0.05);
        assertTrue(fly(arrow, 20).yCoord < -5);
    }
}
