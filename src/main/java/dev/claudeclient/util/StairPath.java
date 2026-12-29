package dev.claudeclient.util;

import net.minecraft.util.AxisAlignedBB;

import java.util.List;

/**
 * Runs the next ticks of walking ahead of time, with and without jumps.
 *
 * <p>A jump in the same tick as a step up loses its height, but keeps the push of the sprint. The player stands again
 * right after it, ready for the next one. Any other jump ends at the front of a step, which takes the speed and the
 * sprint away.
 */
public final class StairPath implements Cloneable {
    private static final int AHEAD = 12;
    /** The longest wait on the ground between two jumps that it tries. */
    private static final int MAX_WAIT = 3;
    /** Blocks that jumping has to win, so that it does not hop around for nothing. */
    private static final double WORTH_IT = 0.3;

    private final List<AxisAlignedBB> blocks;
    /** The way of the keys, the way of the view for the push of a sprint jump, and what a step on the ground adds. */
    private final double wayX, wayZ, viewX, viewZ, push, jumpSpeed;

    private AxisAlignedBB feet;
    private double motionX, motionY, motionZ;
    private boolean onGround, sprinting;

    public StairPath(List<AxisAlignedBB> blocks, AxisAlignedBB feet, double[] motion, double[] way, double[] view, double push, double jumpSpeed, boolean sprinting) {
        this.blocks = blocks;
        this.feet = feet;
        this.motionX = motion[0];
        this.motionY = motion[1];
        this.motionZ = motion[2];
        this.wayX = way[0];
        this.wayZ = way[1];
        this.viewX = view[0];
        this.viewZ = view[1];
        this.push = push;
        this.jumpSpeed = jumpSpeed;
        this.sprinting = sprinting;
        this.onGround = true;
    }

    /** Whether walking on leads up by at least that much within the next ticks. */
    public boolean leadsUp(double height, int ticks) {
        StairPath walk = copy();
        for (int i = 0; i < ticks; i++) walk.tick(false);
        return walk.feet.minY - feet.minY >= height;
    }

    /** Whether to jump in the coming tick, and not later or never. */
    public boolean shouldJump() {
        StairPath walk = copy();
        for (int i = 0; i < AHEAD; i++) walk.tick(false);
        double now = copy().best(AHEAD, 0, true);
        if (now < walk.progress() + WORTH_IT) return false;
        StairPath later = copy();
        later.tick(false);
        return !later.onGround || now >= later.best(AHEAD - 1, 1, false);
    }

    /** The furthest it gets in these ticks. */
    private double best(int ticks, int waited, boolean jumpsNow) {
        double best = Double.NEGATIVE_INFINITY;
        while (ticks > 0 && !onGround) {
            tick(false);
            ticks--;
        }
        if (ticks == 0) return progress();
        if (!jumpsNow && waited < MAX_WAIT) {
            StairPath later = copy();
            later.tick(false);
            best = later.best(ticks - 1, waited + 1, false);
        }
        tick(true);
        // Waiting starts over after every jump.
        return Math.max(best, best(ticks - 1, 0, false));
    }

    private double progress() {
        return (feet.minX + feet.maxX) / 2 * wayX + (feet.minZ + feet.maxZ) / 2 * wayZ;
    }

    /** The same steps as in the game, for normal ground. */
    private void tick(boolean jump) {
        if (Math.abs(motionX) < 0.005) motionX = 0;
        if (Math.abs(motionY) < 0.005) motionY = 0;
        if (Math.abs(motionZ) < 0.005) motionZ = 0;
        if (jump && onGround) {
            motionY = jumpSpeed;
            if (sprinting) {
                motionX += viewX * 0.2;
                motionZ += viewZ * 0.2;
            }
        }
        double friction = onGround ? 0.546 : 0.91;
        double add = 0.98 * (onGround ? sprinting ? push : Math.min(push, 0.1) : sprinting ? 0.026 : 0.02);
        motionX += wayX * add;
        motionZ += wayZ * add;
        move();
        motionY = (motionY - 0.08) * 0.98;
        motionX *= friction;
        motionZ *= friction;
    }

    private void move() {
        double[] flat = slide(feet, motionX, motionY, motionZ);
        AxisAlignedBB moved = feet.offset(flat[0], flat[1], flat[2]);
        // Any other height than planned ends the upward motion, also a step up.
        boolean stopped = flat[1] != motionY, lands = motionY < 0 && stopped;
        if ((onGround || lands) && (flat[0] != motionX || flat[2] != motionZ)) {
            // Up by at most 0.6, ahead, and down again onto the step.
            double up = slide(feet, 0, 0.6, 0)[1];
            AxisAlignedBB high = feet.offset(0, up, 0);
            double[] step = slide(high, motionX, 0, motionZ);
            high = high.offset(step[0], 0, step[2]);
            high = high.offset(0, slide(high, 0, -up, 0)[1], 0);
            if (step[0] * step[0] + step[2] * step[2] > flat[0] * flat[0] + flat[2] * flat[2]) {
                moved = high;
                stopped = true;
                lands = motionY < 0;
                flat[0] = step[0];
                flat[2] = step[2];
            }
        }
        if (flat[0] != motionX || flat[2] != motionZ) sprinting = false;
        if (flat[0] != motionX) motionX = 0;
        if (flat[2] != motionZ) motionZ = 0;
        if (stopped) motionY = 0;
        onGround = lands;
        feet = moved;
    }

    private double[] slide(AxisAlignedBB box, double x, double y, double z) {
        for (AxisAlignedBB block : blocks) y = block.calculateYOffset(box, y);
        box = box.offset(0, y, 0);
        for (AxisAlignedBB block : blocks) x = block.calculateXOffset(box, x);
        box = box.offset(x, 0, 0);
        for (AxisAlignedBB block : blocks) z = block.calculateZOffset(box, z);
        return new double[]{x, y, z};
    }

    private StairPath copy() {
        try {
            return (StairPath) clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
