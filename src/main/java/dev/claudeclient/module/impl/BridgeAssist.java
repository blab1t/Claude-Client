package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.SneakTiming;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.BlockTNT;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** Only presses sneak. Aiming and placing stay with the player, so there are no fake rotations to detect. */
public final class BridgeAssist extends Module {
    private static final String ON_DEPLETION = "On depletion";

    private final NumberSetting maxEdge = add(new NumberSetting("Edge variation", 0.12, 0.02, 0.25, 0.01),
            "How early it may sneak, in blocks before the edge. Different for every block.");
    private final NumberSetting minRelease = add(new NumberSetting("Min sneak release (ms)", 40, 0, 400, 5),
            "The shortest it keeps sneaking once a block is under you.");
    private final NumberSetting maxRelease = add(new NumberSetting("Max sneak release (ms)", 190, 0, 400, 5),
            "The longest it normally keeps sneaking once a block is under you.");
    private final NumberSetting lingerChance = add(new NumberSetting("Sneak too long %", 5, 0, 40, 1),
            "How often it lets go too late, like people do. The next two settings say how much.");
    private final NumberSetting minLinger = add(new NumberSetting("Min too long (ms)", 30, 0, 400, 5),
            "The least it adds when it sneaks too long.");
    private final NumberSetting maxLinger = add(new NumberSetting("Max too long (ms)", 100, 0, 400, 5),
            "The most it adds when it sneaks too long.");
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
    private final NumberSetting minAir = add(new NumberSetting("Min jump sneak (ms)", 500, 50, 800, 10),
            "The shortest it sneaks during a jump. It lets go in the air when the time is up.");
    private final NumberSetting maxAir = add(new NumberSetting("Max jump sneak (ms)", 700, 50, 800, 10),
            "The longest it sneaks during a jump. A normal jump takes 600 ms, and after landing the usual times count.");
    private final ModeSetting nextSlot = add(new ModeSetting("Next blocks", ON_DEPLETION, "Never", ON_DEPLETION),
            "On depletion switches to the next slot with blocks when the ones in your hand are used up.");
    private final NumberSetting minSwitch = add(new NumberSetting("Min switch delay (ms)", 50, 0, 500, 10),
            "The shortest wait before it switches to the next blocks.");
    private final NumberSetting maxSwitch = add(new NumberSetting("Max switch delay (ms)", 150, 0, 500, 10),
            "The longest wait before it switches to the next blocks.");

    private final Random random = new Random();
    private boolean sneaking;
    /** How far before the real edge to sneak. Rolled again for every block. */
    private double edge = 0.05;
    private final SneakTiming timing = new SneakTiming(random);
    /** Ticks until it lets go, or -1 while there is still an edge. */
    private int releaseIn = -1;
    /** Ticks since the feet left the ground, and after how many to sneak. Rolled again for every jump. */
    private int inAir, airDelay;
    /** Ticks it still sneaks in this jump, or -1 before it started. */
    private int airLeft;
    private final SneakTiming airTiming = new SneakTiming(random), switchTiming = new SneakTiming(random);
    /** The slot that had blocks in the last tick, or -1. */
    private int blockSlot = -1;
    /** Ticks until it takes the next blocks, or -1. */
    private int switchIn = -1;

    public BridgeAssist() {
        super("BridgeAssist", Category.PLAYER, "Sneaks at block edges while you bridge.");
        minAir.showWhen(onJump::get);
        maxAir.showWhen(onJump::get);
        minSwitch.showWhen(() -> nextSlot.is(ON_DEPLETION));
        maxSwitch.showWhen(() -> nextSlot.is(ON_DEPLETION));
    }

    /** After this tick's keys and clicks and before its movement, so a block placed right now already counts. */
    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player != mc.thePlayer) return;
        watchBlocks();
        if (mc.currentScreen != null || !isBridging()) {
            release();
            return;
        }
        if (mc.thePlayer.onGround) inAir = 0;
        boolean jumpSneak = !mc.thePlayer.onGround && onJump.get();
        if (mc.thePlayer.onGround ? needsSneak() : jumpSneak && sneaksInAir()) {
            sneaking = true;
            releaseIn = -1;
        } else if (sneaking && releaseIn < 0) {
            // In a jump the time has its own settings and is up already.
            releaseIn = jumpSneak ? 0 : timing.next(minRelease.get(), maxRelease.get(), lingerChance.get(), minLinger.get(), maxLinger.get());
        }
        if (sneaking && releaseIn >= 0 && releaseIn-- == 0) {
            sneaking = false;
            edge = 0.02 + random.nextDouble() * (maxEdge.get() - 0.02);
        }
        KeyBinding sneak = mc.gameSettings.keyBindSneak;
        Input.hold(sneak, sneaking || Input.isHeld(sneak));
    }

    /** Takes the next blocks a moment after the last one in the hand is gone. */
    private void watchBlocks() {
        int slot = mc.thePlayer.inventory.currentItem;
        boolean holdsBlocks = holdsBlocks();
        if (blockSlot != slot || holdsBlocks || nextSlot.is("Never") || mc.currentScreen != null || !looksLikeBridging()) {
            switchIn = -1;
            blockSlot = holdsBlocks ? slot : -1;
            return;
        }
        // Something else in the hand means that the player moved items around.
        if (mc.thePlayer.getHeldItem() != null) {
            blockSlot = switchIn = -1;
            return;
        }
        int next = nextBlocks(slot);
        if (next < 0) {
            blockSlot = switchIn = -1;
            return;
        }
        if (switchIn < 0) switchIn = switchTiming.next(minSwitch.get(), maxSwitch.get(), 0, 0, 0);
        if (switchIn-- > 0) return;
        mc.thePlayer.inventory.currentItem = blockSlot = next;
        switchIn = -1;
    }

    /** The closest slot to the right with blocks to walk on, starting over at the left. */
    private static int nextBlocks(int from) {
        for (int i = 1; i < 9; i++) {
            ItemStack stack = mc.thePlayer.inventory.mainInventory[(from + i) % 9];
            if (stack != null && stack.stackSize > 0 && stack.getItem() instanceof ItemBlock && isForBridges(((ItemBlock) stack.getItem()).getBlock())) return (from + i) % 9;
        }
        return -1;
    }

    /** Glass counts, although the game does not call it a full block. Nothing that falls, explodes or opens. */
    private static boolean isForBridges(Block block) {
        if (block instanceof BlockContainer || block instanceof BlockFalling || block instanceof BlockTNT || block instanceof BlockWorkbench) return false;
        block.setBlockBoundsForItemRender();
        return block.getMaterial().blocksMovement() && block.getBlockBoundsMinX() == 0 && block.getBlockBoundsMaxX() == 1
                && block.getBlockBoundsMinZ() == 0 && block.getBlockBoundsMaxZ() == 1 && block.getBlockBoundsMinY() == 0 && block.getBlockBoundsMaxY() == 1;
    }

    private static boolean holdsBlocks() {
        return mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemBlock;
    }

    /** While it waits for the next blocks, the empty hand does not count. */
    private boolean isBridging() {
        return looksLikeBridging() && (!blocksOnly.get() || switchIn >= 0 || holdsBlocks());
    }

    private boolean looksLikeBridging() {
        if (mc.thePlayer.capabilities.isFlying || mc.thePlayer.rotationPitch < minPitch.get()) return false;
        return !backwardsOnly.get() || Input.isHeld(mc.gameSettings.keyBindBack);
    }

    private boolean needsSneak() {
        double[] way = Look.walkingDirection();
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

    /** A moment after leaving the ground, only with an edge close enough to land on, and only for the chosen time. */
    private boolean sneaksInAir() {
        if (inAir++ == 0) {
            airDelay = random.nextInt(5);
            airLeft = -1;
        }
        double[] way = Look.walkingDirection();
        if (airLeft < 0 && (sneaking || inAir > airDelay && isOpen(3, 0, way[0], way[1]))) {
            airLeft = Math.max(1, airTiming.next(minAir.get(), maxAir.get(), 0, 0, 0));
        }
        return airLeft > 0 && airLeft-- > 0;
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

    private void release() {
        if (!sneaking) return;
        sneaking = false;
        releaseIn = -1;
        KeyBinding sneak = mc.gameSettings.keyBindSneak;
        Input.hold(sneak, mc.currentScreen == null && Input.isHeld(sneak));
    }

    @Override
    protected void onDisable() {
        release();
        blockSlot = switchIn = -1;
    }
}
