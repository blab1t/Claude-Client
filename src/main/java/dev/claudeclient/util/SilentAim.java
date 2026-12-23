package dev.claudeclient.util;

/**
 * The view the server gets while the aim is silent. It is a view of its own: the player cannot see it, so their mouse
 * would only pull it off the target. And a player who follows the target too would make it move twice as far.
 */
public final class SilentAim {
    private final HumanAim aim;
    /** How far the server's view is away from the player's. */
    private double offYaw, offPitch;
    private double realYaw, realPitch;
    private boolean aiming;

    public SilentAim(HumanAim aim) {
        this.aim = aim;
    }

    /** Starts a tick, with the view on the own screen. */
    public void look(double yaw, double pitch) {
        if (aiming) {
            // The mouse moved the own view only.
            offYaw -= yaw - realYaw;
            offPitch -= pitch - realPitch;
        }
        realYaw = yaw;
        realPitch = pitch;
    }

    public double yaw() {
        return realYaw + offYaw;
    }

    public double pitch() {
        return realPitch + offPitch;
    }

    public double offYaw() {
        return offYaw;
    }

    public double offPitch() {
        return offPitch;
    }

    /** Makes the turn the aim has decided on, seen from {@link #yaw} and {@link #pitch}. */
    public void turn() {
        aiming = true;
        offYaw += aim.yaw;
        offPitch += aim.pitch;
    }

    /** Nobody to aim at. The mouse counts again, and what is left of the turn goes away quickly. */
    public void giveBack(double now) {
        if (aiming) aim.forget();
        aiming = false;
        if (Math.hypot(offYaw, offPitch) < 0.5) {
            reset();
            return;
        }
        aim.speed = 10;
        aim.strength = 1;
        aim.move(now, offYaw, offPitch, 0, 0, false);
        offYaw += aim.yaw;
        offPitch += aim.pitch;
    }

    public void reset() {
        aiming = false;
        offYaw = offPitch = 0;
    }
}
