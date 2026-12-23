package dev.claudeclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.Random;

/**
 * Turns the player, for real or silently. Pass turns through {@link #snap} first: a real mouse can only turn in
 * whole counts, and anticheats check that.
 */
public final class Look {
    private static final Minecraft mc = Minecraft.getMinecraft();

    /** The player during a silent turn, and where they really look. */
    private static EntityPlayerSP turned;
    private static float realYaw, realPitch;
    private static boolean headIsOff;
    /** Forward, back, left and right as they were before {@link #steer} changed them, or null. */
    private static boolean[] realKeys;
    private static final Steering steering = new Steering(new Random());

    /** Degrees the view turns per mouse count at the player's sensitivity. */
    public static double step() {
        float f = mc.gameSettings.mouseSensitivity * 0.6f + 0.2f;
        return f * f * f * 8 * 0.15;
    }

    /** Rounds a turn to whole mouse counts. */
    public static double snap(double degrees) {
        return Math.round(degrees / step()) * step();
    }

    /** Turns the real view the way the mouse does. */
    public static void turn(double yaw, double pitch) {
        if (yaw == 0 && pitch == 0) return;
        mc.thePlayer.setAngles((float) (yaw / 0.15), (float) (-pitch / 0.15));
        if (turned == null) return;
        realYaw += yaw;
        realPitch = MathHelper.clamp_float(realPitch + (float) pitch, -90, 90);
    }

    /** Where the own screen faces, also during a silent turn. */
    public static float realYaw() {
        return turned == null ? mc.thePlayer.rotationYaw : realYaw;
    }

    public static float realPitch() {
        return turned == null ? mc.thePlayer.rotationPitch : realPitch;
    }

    /**
     * Turns for the current tick only: the server gets it, the own screen does not show it. At the start of a
     * client tick it also decides what clicks hit; at the start of the player's update, clicks are already done.
     */
    public static void turnSilently(double yaw, double pitch) {
        if (yaw == 0 && pitch == 0) return;
        EntityPlayerSP player = mc.thePlayer;
        if (turned == null) {
            turned = player;
            realYaw = player.rotationYaw;
            realPitch = player.rotationPitch;
        }
        player.rotationYaw += yaw;
        player.rotationPitch = MathHelper.clamp_float(player.rotationPitch + (float) pitch, -90, 90);
        player.rotationYawHead = player.rotationYaw;
    }

    /** Yaw and pitch that look from one point at another. */
    public static double[] angles(Vec3 from, Vec3 to) {
        double x = to.xCoord - from.xCoord, y = to.yCoord - from.yCoord, z = to.zCoord - from.zCoord;
        return new double[]{Math.toDegrees(Math.atan2(z, x)) - 90, -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)))};
    }

    /** Blocks from a point to the closest one of the box. */
    public static double distance(Vec3 from, AxisAlignedBB box) {
        double x = Math.max(0, Math.max(box.minX - from.xCoord, from.xCoord - box.maxX));
        double y = Math.max(0, Math.max(box.minY - from.yCoord, from.yCoord - box.maxY));
        double z = Math.max(0, Math.max(box.minZ - from.zCoord, from.zCoord - box.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    public static Vec3 direction(double yaw, double pitch) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    /** Whether a look from the eyes in this direction meets the box. */
    public static boolean meets(AxisAlignedBB box, Vec3 eyes, double yaw, double pitch, double reach) {
        Vec3 way = direction(yaw, pitch);
        Vec3 end = eyes.addVector(way.xCoord * reach, way.yCoord * reach, way.zCoord * reach);
        return box.isVecInside(eyes) || box.calculateIntercept(eyes, end) != null;
    }

    /** Vanilla aims clicks with the head, so it has to be back in time. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onTickStart(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !headIsOff) return;
        headIsOff = false;
        if (mc.thePlayer != null) mc.thePlayer.rotationYawHead = mc.thePlayer.rotationYaw;
    }

    /** First of all tick end handlers, so that every module sees the real view again. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (realKeys != null) press(realKeys);
        realKeys = null;
        if (turned == null) return;
        turned.rotationYaw = turned.prevRotationYaw = realYaw;
        turned.rotationPitch = turned.prevRotationPitch = realPitch;
        // In third person the head stays turned until the next tick, which shows what other players see.
        if (mc.gameSettings.thirdPersonView == 0) turned.rotationYawHead = realYaw;
        else headIsOff = true;
        // The hand on the screen lags behind the view and would swing along with the turn.
        turned.renderArmYaw = turned.prevRenderArmYaw + (realYaw - turned.prevRenderArmYaw) / 2;
        turned.renderArmPitch = turned.prevRenderArmPitch + (realPitch - turned.prevRenderArmPitch) / 2;
        turned = null;
    }

    /** Last, when all silent turns of this tick are known. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player != mc.thePlayer) return;
        steer(turned == null ? 0 : turned.rotationYaw - realYaw);
    }

    /** Movement follows the turned view, so other keys are pressed to keep walking where the own screen faces. */
    private static void steer(double turn) {
        if (turn == 0 && steering.isDone()) return;
        EntityPlayerSP player = mc.thePlayer;
        KeyBinding[] keys = directions();
        boolean[] before = new boolean[keys.length];
        boolean held = false;
        for (int i = 0; i < keys.length; i++) {
            before[i] = keys[i].isKeyDown();
            held |= before[i] || Input.isHeld(keys[i]);
        }
        // Whoever stands still looks for a new way, and a wall decides on its own where someone ends up.
        if (!held || player.isCollidedHorizontally) steering.reset();
        steering.push = player.onGround ? player.getAIMoveSpeed() : player.jumpMovementFactor;
        steering.friction = player.onGround ? 0.546 : 0.91;
        int ahead = (before[0] ? 1 : 0) - (before[1] ? 1 : 0), right = (before[3] ? 1 : 0) - (before[2] ? 1 : 0);
        if (ahead == 0 && right == 0) {
            steering.slide();
            return;
        }
        double own = Math.toDegrees(Math.atan2(right, ahead)), yaw = player.rotationYaw - turn;
        steering.sprinting = player.isSprinting();
        steering.jumping = jumpsNow() && (steering.sprinting || mc.gameSettings.keyBindSprint.isKeyDown());
        steering.tolerance = isNearFall(yaw + own) ? 0.08 : 0.25;
        double way = Math.toRadians(45 * steering.next(yaw, own, turn));
        ahead = (int) Math.round(Math.cos(way));
        right = (int) Math.round(Math.sin(way));
        realKeys = before;
        press(new boolean[]{ahead > 0, ahead < 0, right < 0, right > 0});
    }

    /** Whether the player jumps in this tick. A sprint jump goes where the server's view points, whatever the keys. */
    public static boolean jumpsNow() {
        return mc.gameSettings.keyBindJump.isKeyDown() && canJump();
    }

    /** Whether the player would jump in this tick with the key pressed. */
    public static boolean canJump() {
        EntityPlayerSP player = mc.thePlayer;
        if (!player.onGround || player.isInWater() || player.isInLava() || player.isRiding()) return false;
        int wait = ReflectionHelper.getPrivateValue(EntityLivingBase.class, player, "jumpTicks", "field_70773_bE");
        return wait <= 1;
    }

    /**
     * Where the pressed keys lead, as x and z. Unlike the motion, this is also right while standing at an edge.
     * Silent turns do not change it, because {@link #steer} keeps the own way.
     */
    public static double[] walkingDirection() {
        KeyBinding[] keys = directions();
        int ahead = (keys[0].isKeyDown() ? 1 : 0) - (keys[1].isKeyDown() ? 1 : 0);
        int left = (keys[2].isKeyDown() ? 1 : 0) - (keys[3].isKeyDown() ? 1 : 0);
        double yaw = Math.toRadians(realYaw()), sin = Math.sin(yaw), cos = Math.cos(yaw);
        double length = Math.max(1, Math.sqrt(ahead * ahead + left * left));
        return new double[]{(left * cos - ahead * sin) / length, (ahead * cos + left * sin) / length};
    }

    /** Whether there is nothing to stand on next to this way. */
    private static boolean isNearFall(double way) {
        double radians = Math.toRadians(way), x = -Math.cos(radians) * 0.9, z = -Math.sin(radians) * 0.9;
        AxisAlignedBB box = mc.thePlayer.getEntityBoundingBox();
        AxisAlignedBB below = new AxisAlignedBB(box.minX, box.minY - 3, box.minZ, box.maxX, box.minY - 0.01, box.maxZ);
        return mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, below.offset(x, 0, z)).isEmpty()
                || mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, below.offset(-x, 0, -z)).isEmpty();
    }

    private static KeyBinding[] directions() {
        GameSettings keys = mc.gameSettings;
        return new KeyBinding[]{keys.keyBindForward, keys.keyBindBack, keys.keyBindLeft, keys.keyBindRight};
    }

    private static void press(boolean[] down) {
        KeyBinding[] keys = directions();
        for (int i = 0; i < keys.length; i++) Input.hold(keys[i], down[i]);
    }
}
