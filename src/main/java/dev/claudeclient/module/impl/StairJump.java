package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.SneakTiming;
import dev.claudeclient.util.StairPath;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** Every sprint jump gives a push. On stairs the ground comes up quickly, so the next push comes sooner than usual. */
public final class StairJump extends Module {
    private final NumberSetting chance = add(new NumberSetting("Chance %", 95, 5, 100, 5),
            "How many of the good moments it uses.");
    private final NumberSetting minDelay = add(new NumberSetting("Min delay (ms)", 0, 0, 200, 5),
            "The shortest it is late with a jump.");
    private final NumberSetting maxDelay = add(new NumberSetting("Max delay (ms)", 30, 0, 200, 5),
            "The longest it is late with a jump. More looks more human, but costs speed.");
    private final BooleanSetting slabs = add(new BooleanSetting("Also slabs", true),
            "Also jumps up stairs that are made of slabs.");

    private final Random random = new Random();
    private final SneakTiming delays = new SneakTiming(random);
    /** Ticks until the jump, or -1 without one. */
    private int jumpIn = -1;
    /** Ticks without a new try after a moment that it left out. */
    private int pause;
    private boolean pressing;

    public StairJump() {
        super("Stair Jump", Category.MOVEMENT, "Jumps at the right moments while you walk up stairs, which is faster.");
    }

    /** After this tick's keys and before its movement. */
    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player != mc.thePlayer) return;
        letGo();
        if (pause > 0) pause--;
        if (!mc.thePlayer.onGround || !canJump()) {
            jumpIn = -1;
            return;
        }
        if (jumpIn < 0) {
            if (pause > 0 || !isGoodMoment()) return;
            if (random.nextInt(100) >= chance.get()) {
                pause = 3 + random.nextInt(5);
                return;
            }
            jumpIn = delays.next(minDelay.get(), maxDelay.get(), 0, 0, 0);
        }
        if (jumpIn-- > 0) return;
        Input.hold(mc.gameSettings.keyBindJump, true);
        pressing = true;
    }

    /** Whoever jumps or sneaks does that on purpose. */
    private static boolean canJump() {
        return mc.currentScreen == null && !Input.isHeld(mc.gameSettings.keyBindJump) && !mc.gameSettings.keyBindSneak.isKeyDown()
                && !mc.thePlayer.capabilities.isFlying && !mc.thePlayer.isInWater() && !mc.thePlayer.isInLava() && !mc.thePlayer.isUsingItem();
    }

    private boolean isGoodMoment() {
        double[] way = Look.walkingDirection();
        if (way[0] == 0 && way[1] == 0) return false;
        AxisAlignedBB feet = mc.thePlayer.getEntityBoundingBox();
        if (!stairsIn(feet.addCoord(way[0] * 0.8, 0, way[1] * 0.8))) return false;

        double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
        double jumpSpeed = 0.42;
        if (mc.thePlayer.isPotionActive(Potion.jump)) jumpSpeed += (mc.thePlayer.getActivePotionEffect(Potion.jump).getAmplifier() + 1) * 0.1;
        StairPath path = new StairPath(mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, feet.addCoord(way[0] * 9, 0, way[1] * 9).expand(1, 9, 1)),
                feet, new double[]{mc.thePlayer.motionX, mc.thePlayer.motionY, mc.thePlayer.motionZ}, way,
                new double[]{-Math.sin(yaw), Math.cos(yaw)}, mc.thePlayer.getAIMoveSpeed(), jumpSpeed, mc.thePlayer.isSprinting());
        return path.leadsUp(0.4, 6) && path.shouldJump();
    }

    private boolean stairsIn(AxisAlignedBB box) {
        BlockPos from = new BlockPos(box.minX, box.minY, box.minZ), to = new BlockPos(box.maxX, box.minY + 0.6, box.maxZ);
        for (BlockPos pos : BlockPos.getAllInBox(from, to)) {
            Block block = mc.theWorld.getBlockState(pos).getBlock();
            if (block instanceof BlockStairs || slabs.get() && block instanceof BlockSlab) return true;
        }
        return false;
    }

    private void letGo() {
        if (!pressing) return;
        pressing = false;
        KeyBinding jump = mc.gameSettings.keyBindJump;
        Input.hold(jump, mc.currentScreen == null && Input.isHeld(jump));
    }

    @Override
    protected void onDisable() {
        letGo();
        jumpIn = -1;
        pause = 0;
    }
}
