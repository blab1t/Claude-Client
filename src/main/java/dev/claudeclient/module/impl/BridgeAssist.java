package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** Only presses sneak. Aiming and placing stay with the player, so there are no fake rotations to detect. */
public final class BridgeAssist extends Module {
    private final NumberSetting maxEdge = add(new NumberSetting("Edge variation", 0.12, 0.02, 0.25, 0.01),
            "How early it may sneak, in blocks before the edge. Different for every block.");
    private final NumberSetting minRelease = add(new NumberSetting("Min sneak release (ms)", 60, 0, 400, 5),
            "The shortest it keeps sneaking once a block is under you.");
    private final NumberSetting maxRelease = add(new NumberSetting("Max sneak release (ms)", 140, 0, 400, 5),
            "The longest it normally keeps sneaking once a block is under you.");
    private final NumberSetting lingerChance = add(new NumberSetting("Sneak too long %", 5, 0, 40, 1),
            "How often it lets go clearly too late, like people do.");
    private final NumberSetting minPitch = add(new NumberSetting("Min look down angle", 60, 0, 90, 1),
            "Only works while you look down at least this far. 90 is straight down.");
    private final BooleanSetting backwardsOnly = add(new BooleanSetting("Only walking backwards", true),
            "Only works while you hold the back key.");
    private final BooleanSetting blocksOnly = add(new BooleanSetting("Only holding blocks", true),
            "Only works with blocks in your hand.");
    private final BooleanSetting avoidDouble = add(new BooleanSetting("Avoid double sneaking", false),
            "Diagonally, waits for the corner of the block and sneaks once there instead of once per edge.");
    private final BooleanSetting onJump = add(new BooleanSetting("Sneak on jump", false),
            "Also sneaks in the air when you jump near an edge, so you do not walk off after landing.");

    private final Random random = new Random();
    private boolean sneaking;
    /** How far before the real edge to sneak. Rolled again for every block. */
    private double edge = 0.05;
    private double releaseAt;
    /** Slowly wandering rhythm: a bridge gets a bit slower or faster over time. */
    private double rhythm;
    /** Ticks since the feet left the ground, and after how many to sneak. Rolled again for every jump. */
    private int inAir, airDelay;

    public BridgeAssist() {
        super("BridgeAssist", Category.PLAYER, "Sneaks at block edges while you bridge.");
    }

    /** After this tick's keys and clicks and before its movement, so a block placed right now already counts. */
    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player != mc.thePlayer) return;
        if (mc.currentScreen != null || !isBridging()) {
            release();
            return;
        }
        double now = System.nanoTime() / 1e6;
        if (mc.thePlayer.onGround) inAir = 0;
        if (mc.thePlayer.onGround ? needsSneak() : onJump.get() && sneaksInAir()) {
            sneaking = true;
            releaseAt = 0;
        } else if (sneaking && releaseAt == 0) {
            releaseAt = now + releaseDelay();
        }
        if (sneaking && releaseAt != 0 && now >= releaseAt) {
            sneaking = false;
            edge = 0.02 + random.nextDouble() * (maxEdge.get() - 0.02);
        }
        KeyBinding sneak = mc.gameSettings.keyBindSneak;
        Input.hold(sneak, sneaking || Input.isHeld(sneak));
    }

    private boolean isBridging() {
        if (mc.thePlayer.capabilities.isFlying || mc.thePlayer.rotationPitch < minPitch.get()) return false;
        if (backwardsOnly.get() && !Input.isHeld(mc.gameSettings.keyBindBack)) return false;
        return !blocksOnly.get() || mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemBlock;
    }

    private boolean needsSneak() {
        double[] way = walkingDirection();
        // How far vanilla moves in this tick without sneaking: what friction left of the motion, plus one push.
        double push = mc.thePlayer.getAIMoveSpeed();
        double stepX = mc.thePlayer.motionX + way[0] * push, stepZ = mc.thePlayer.motionZ + way[1] * push;
        boolean diagonal = Math.min(Math.abs(way[0]), Math.abs(way[1])) > 0.4 * Math.max(Math.abs(way[0]), Math.abs(way[1]));
        if (!avoidDouble.get() || !diagonal) return isOpen(edge, stepX, stepZ);

        // One diagonal step takes two blocks. Both get placed during the same sneak, so it lasts until the way is free.
        if (sneaking && isOpen(0, way[0] * 0.63, way[1] * 0.63)) return true;
        double x = Math.signum(way[0]) * 0.6, z = Math.signum(way[1]) * 0.6;
        boolean atCorner = isOpen(edge, x / 2, 0) && isOpen(edge, 0, z / 2);
        boolean cornerAhead = isOpen(edge, x, 0) && isOpen(edge, 0, z);
        // Shortly before the corner there may be time to place without sneaking, so only sneak instead of falling.
        return isOpen(cornerAhead && !atCorner ? 0.02 : edge, stepX, stepZ);
    }

    /** A moment after leaving the ground, and only with an edge close enough to land on. */
    private boolean sneaksInAir() {
        if (inAir++ == 0) airDelay = random.nextInt(5);
        double[] way = walkingDirection();
        return sneaking || inAir > airDelay && isOpen(3, 0, way[0], way[1]);
    }

    /** Where the pressed keys lead, as x and z. Unlike the motion, this is also right while standing at an edge. */
    private static double[] walkingDirection() {
        GameSettings keys = mc.gameSettings;
        int ahead = (keys.keyBindForward.isKeyDown() ? 1 : 0) - (keys.keyBindBack.isKeyDown() ? 1 : 0);
        int left = (keys.keyBindLeft.isKeyDown() ? 1 : 0) - (keys.keyBindRight.isKeyDown() ? 1 : 0);
        double yaw = Math.toRadians(mc.thePlayer.rotationYaw), sin = Math.sin(yaw), cos = Math.cos(yaw);
        double length = Math.max(1, Math.sqrt(ahead * ahead + left * left));
        return new double[]{(left * cos - ahead * sin) / length, (ahead * cos + left * sin) / length};
    }

    /** Whether nothing would be under the feet after moving that far. The margin makes the feet smaller. */
    private static boolean isOpen(double margin, double x, double z) {
        return isOpen(0.5, margin, x, z);
    }

    /** The same for a fall of at least that depth. */
    private static boolean isOpen(double depth, double margin, double x, double z) {
        AxisAlignedBB box = mc.thePlayer.getEntityBoundingBox();
        AxisAlignedBB feet = new AxisAlignedBB(box.minX + margin, box.minY - depth, box.minZ + margin, box.maxX - margin, box.minY - 0.01, box.maxZ - margin);
        return mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, feet.offset(x, 0, z)).isEmpty();
    }

    /** Bell curve between min and max around the current rhythm, sometimes held clearly too long. */
    private double releaseDelay() {
        double low = Math.min(minRelease.get(), maxRelease.get()), high = Math.max(minRelease.get(), maxRelease.get());
        rhythm = rhythm * 0.9 + random.nextGaussian() * 0.08;
        double t = 0.5 + rhythm + random.nextGaussian() * 0.17;
        double delay = low + (high - low) * Math.max(0, Math.min(1, t));
        return random.nextInt(100) < lingerChance.get() ? delay + 80 + random.nextDouble() * 220 : delay;
    }

    private void release() {
        if (!sneaking) return;
        sneaking = false;
        releaseAt = 0;
        KeyBinding sneak = mc.gameSettings.keyBindSneak;
        Input.hold(sneak, mc.currentScreen == null && Input.isHeld(sneak));
    }

    @Override
    protected void onDisable() {
        release();
    }
}
