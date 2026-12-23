package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Knockback;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.Players;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Extra knockback from sprinting or the enchantment follows the attacker's yaw, not their position. A hit reaches
 * the server before that tick's rotation does, so it uses the yaw of the tick before.
 *
 * <p>That gives the order here: keep a click back for one tick, send the turn in that tick, then hit while already
 * looking at the target again. The server sees a flick, and a hit with the target in the crosshair.
 */
public final class KbDisplace extends Module {
    private final ModeSetting direction = add(new ModeSetting("Direction", "Void", "Void", "Left", "Right", "Random"),
            "Where to push the target. Void aims exactly where they fall, Left and Right straight to the side.");
    private final ModeSetting onFlat = add(new ModeSetting("Void mode on flat", "Random", "Off", "Left", "Right", "Random"),
            "What Void does when there is no fall within reach.");
    private final NumberSetting voidRange = add(new NumberSetting("Void range", 6, 2, 12, 1),
            "How far around the target Void looks for a fall, in blocks.");
    private final BooleanSetting edgesOnly = add(new BooleanSetting("Only near edges", false),
            "Leaves hits alone unless the target is close to a fall.");
    private final NumberSetting edgeDistance = add(new NumberSetting("Edge distance", 4, 1, 8, 1),
            "How close to a fall counts as near, in blocks.");
    private final NumberSetting maxTurn = add(new NumberSetting("Max turn", 180, 5, 180, 1),
            "How far it may turn. Straight to the side is 90 degrees. Less is harder to notice, but pushes less.");
    private final NumberSetting variation = add(new NumberSetting("Angle variation", 3, 0, 10, 0.5),
            "How much the direction differs from hit to hit, in degrees.");
    private final NumberSetting chance = add(new NumberSetting("Chance %", 80, 5, 100, 5),
            "How many of your hits get displaced.");
    private final BooleanSetting stayOnTarget = add(new BooleanSetting("Never leave target", false),
            "Turns only as far as the crosshair stays on the target. Safest, but barely moves anyone.");
    private final BooleanSetting resetSprint = add(new BooleanSetting("W-tap after hits", true),
            "Lets go of W for a moment after a hit. Only the first hit of a sprint has knockback to steer.");
    private final BooleanSetting silent = add(new BooleanSetting("Silent", true),
            "Only the server sees the turn. Your own screen stays still.");

    private final Random random = new Random();
    /** Decided once per hit, so that a low chance is not rolled again every tick. */
    private EntityLivingBase decidedFor;
    private boolean use;
    private double wobble;
    private int side;

    /** A click kept back until the server has the turn. */
    private boolean clickWaiting, clickIsReal;
    private double planned;
    /** Turn still left in the tick of the hit. Nobody flicks back to exactly the same spot. */
    private double leftover;
    private int untilNext;
    /** Whether the flicked click has hit nobody so far. */
    private boolean missed;

    /** Whether the client told the server it sprints, and whether a hit has used that sprint up since. */
    private boolean sprintSent, sprintSpent;
    private EntityLivingBase attacked;
    private boolean attackedSprinting;
    private int hurtBefore, sinceAttack;
    /** Above 0: ticks until W is let go. Below 0: ticks it stays up. */
    private int tap;

    private double turn, shown, shownBefore;

    public KbDisplace() {
        super("KB Displace", Category.COMBAT, "Flicks your aim right before a hit to steer the knockback.");
    }

    /** Last, so that clicks queued by other modules in this tick are included. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTickStart(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        tapForward();
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        if (clickWaiting) {
            // The server has the turn now. Clicks made in the meantime melt into this one.
            clickWaiting = false;
            takeClicks(attack);
            if (mc.currentScreen != null) return;
            if (clickIsReal) KeyBinding.setKeyBindState(attack.getKeyCode(), Input.isHeld(attack));
            KeyBinding.onTick(attack.getKeyCode());
            leftover = Look.snap(keepOn(decidedFor, planned * (0.1 + random.nextDouble() * 0.25)));
            untilNext = 3 + pingTicks();
            missed = true;
        } else if (mc.currentScreen == null && (planned = planTurn()) != 0 && takeClicks(attack)) {
            clickWaiting = true;
            clickIsReal = false;
        }
    }

    /** A real click arrives in the middle of the tick, after the handler above. */
    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        if (!event.buttonstate || event.button - 100 != mc.gameSettings.keyBindAttack.getKeyCode() || clickWaiting) return;
        if ((planned = planTurn()) == 0) return;
        event.setCanceled(true);
        clickWaiting = clickIsReal = true;
    }

    private static boolean takeClicks(KeyBinding key) {
        boolean any = false;
        while (key.isPressed()) any = true;
        return any;
    }

    /** After this tick's clicks, before its movement and rotation are sent. */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player != mc.thePlayer) return;
        turn = clickWaiting ? planned : leftover;
        leftover = 0;
        Look.turnSilently(turn, 0);
    }

    @SubscribeEvent
    public void onTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) return;
        shownBefore = shown;
        shown = turn;
        turn = 0;
        // Nothing to wait for after a miss, so the next click may flick again.
        untilNext = missed ? 0 : Math.max(0, untilNext - 1);
        missed = false;
        // At this point the server was told exactly this.
        sprintSent = mc.thePlayer.isSprinting();
        if (!sprintSent) sprintSpent = false;
        watchHit();
    }

    @SubscribeEvent
    public void onCamera(EntityViewRenderEvent.CameraSetup event) {
        double offset = shownBefore + (shown - shownBefore) * event.renderPartialTicks;
        // In third person the head already shows it.
        if (offset == 0 || silent.get() || mc.gameSettings.thirdPersonView != 0) return;
        event.yaw += offset;
        mc.renderGlobal.setDisplayListEntitiesDirty();
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (event.entityPlayer != mc.thePlayer || !(event.target instanceof EntityLivingBase)) return;
        // Clicks are faster than the server's answer: the hit that shows up next may be one of the earlier ones.
        if (attacked != event.target) {
            attacked = (EntityLivingBase) event.target;
            hurtBefore = attacked.hurtTime;
        }
        attackedSprinting = serverSeesSprint();
        sinceAttack = 0;
        missed = false;
    }

    /** A hit that did damage makes the target flash red. On the server it also ends the attacker's sprint. */
    private void watchHit() {
        if (attacked == null) return;
        if (attacked.hurtTime > hurtBefore) {
            if (attackedSprinting) {
                sprintSpent = true;
                if (resetSprint.get()) tap = 1 + random.nextInt(3);
            }
            attacked = decidedFor = null;
        } else if (sinceAttack++ > 10 + pingTicks()) {
            attacked = null;
        } else {
            hurtBefore = attacked.hurtTime;
        }
    }

    /** The client is not told that a hit ended the sprint, and goes on without telling the server to start again. */
    private boolean serverSeesSprint() {
        return sprintSent && !sprintSpent;
    }

    private void tapForward() {
        KeyBinding forward = mc.gameSettings.keyBindForward;
        boolean held = mc.currentScreen == null && Input.isHeld(forward);
        if (tap > 0 && --tap == 0 && held && !serverSeesSprint()) {
            tap = -1 - random.nextInt(3);
        } else if (tap < 0 && ++tap == 0) {
            KeyBinding.setKeyBindState(forward.getKeyCode(), held);
            // Same as pressing the sprint key together with W.
            if (held && !mc.thePlayer.isUsingItem()) mc.thePlayer.setSprinting(true);
        }
        if (tap < 0) KeyBinding.setKeyBindState(forward.getKeyCode(), false);
    }

    /** The turn for the next hit in degrees, 0 when there is nothing to steer. */
    private double planTurn() {
        // A sprint jump goes where the server's view points, so a turn in that tick would throw the player off to the side.
        if (untilNext > 0 || knockbackLevel() == 0 || Look.jumpsNow() || Velocity.needsHit()) return 0;
        EntityLivingBase target = targetAhead();
        // Hits only count again once the target has stopped flashing; with a high ping, a bit earlier on this side.
        if (target == null || target.hurtTime > 1 + pingTicks()) return 0;
        if (decidedFor != target) {
            decidedFor = target;
            use = random.nextInt(100) < chance.get();
            wobble = random.nextGaussian() * variation.get();
            side = random.nextBoolean() ? 1 : -1;
        }
        return use ? Look.snap(chooseTurn(target)) : 0;
    }

    /** The closest enemy or mob under the crosshair, or null. Blocks in front hide it. */
    private EntityLivingBase targetAhead() {
        double reach = reach();
        Vec3 eyes = mc.thePlayer.getPositionEyes(1f), way = Look.direction(mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch);
        Vec3 end = eyes.addVector(way.xCoord * reach, way.yCoord * reach, way.zCoord * reach);
        MovingObjectPosition block = mc.theWorld.rayTraceBlocks(eyes, end);
        double nearest = block == null ? reach : eyes.distanceTo(block.hitVec);
        EntityLivingBase found = null;
        AxisAlignedBB area = mc.thePlayer.getEntityBoundingBox().expand(reach, reach, reach);
        for (EntityLivingBase entity : mc.theWorld.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            // The server ignores hits from 6 blocks on, which only creative players can reach.
            if (!Players.isTarget(entity, true) || mc.thePlayer.getDistanceSqToEntity(entity) >= 36) continue;
            AxisAlignedBB box = entity.getEntityBoundingBox().expand(0.1, 0.1, 0.1);
            MovingObjectPosition hit = box.calculateIntercept(eyes, end);
            if (hit == null && !box.isVecInside(eyes)) continue;
            double distance = hit == null ? 0 : eyes.distanceTo(hit.hitVec);
            if (distance >= nearest) continue;
            nearest = distance;
            found = entity;
        }
        return found;
    }

    /** Vanilla's 3 blocks, or 6 in creative, plus what someone running at the target gains in a tick. */
    private static double reach() {
        return mc.playerController.extendedReach() ? 6 : 3.5;
    }

    /** Ticks until the answer to a hit can be seen here. At least one, even in singleplayer. */
    private static int pingTicks() {
        NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        return info == null ? 1 : Math.max(1, Math.min(8, (info.getResponseTime() + 49) / 50));
    }

    private int knockbackLevel() {
        return EnchantmentHelper.getKnockbackModifier(mc.thePlayer) + (serverSeesSprint() ? 1 : 0);
    }

    private double chooseTurn(EntityLivingBase target) {
        double max = maxTurn.get();
        if (direction.is("Void") || edgesOnly.get()) {
            Knockback hit = new Knockback(groundAt(target), target.posX, target.posZ, mc.thePlayer.posX, mc.thePlayer.posZ, knockbackLevel());
            double distance = hit.distanceToVoid();
            if (edgesOnly.get() && distance > edgeDistance.get()) return 0;
            if (direction.is("Void") && distance <= voidRange.get()) {
                double best = hit.bestTurn(mc.thePlayer.rotationYaw, max, side);
                return best == 0 ? 0 : limit(target, clamp(best + wobble, max));
            }
        }
        String way = direction.is("Void") ? onFlat.get() : direction.get();
        if (way.equals("Off")) return 0;
        int sign = way.equals("Left") ? -1 : way.equals("Right") ? 1 : side;
        return limit(target, clamp(sign * 90 + wobble, max));
    }

    private static double clamp(double value, double max) {
        return Math.max(-max, Math.min(max, value));
    }

    private static Knockback.Ground groundAt(EntityLivingBase target) {
        // On half blocks, the feet are inside the block they stand on.
        int feetY = (int) Math.ceil(target.posY - 0.01);
        return new Knockback.Ground() {
            @Override
            public boolean isVoid(int x, int z) {
                BlockPos feet = new BlockPos(x, feetY, z);
                return !endsPath(feet) && KbDisplace.isVoid(feet);
            }

            @Override
            public boolean isWall(int x, int z) {
                return endsPath(new BlockPos(x, feetY, z));
            }
        };
    }

    /** A wall, or an area the server has not sent, which looks empty but is not void. */
    private static boolean endsPath(BlockPos feet) {
        return !mc.theWorld.isBlockLoaded(feet, false) || blocks(feet) || blocks(feet.up());
    }

    private static boolean isVoid(BlockPos feet) {
        ExtendedBlockStorage[] sections = mc.theWorld.getChunkFromBlockCoords(feet).getBlockStorageArray();
        for (int y = feet.getY() - 1; y >= 0; y--) {
            if (sections[y >> 4] == null) {
                // Nothing in these 16 blocks. This gets checked for hundreds of columns.
                y = y >> 4 << 4;
                continue;
            }
            BlockPos pos = new BlockPos(feet.getX(), y, feet.getZ());
            if (blocks(pos) || mc.theWorld.getBlockState(pos).getBlock().getMaterial().isLiquid()) return false;
        }
        return true;
    }

    private static boolean blocks(BlockPos pos) {
        return mc.theWorld.getBlockState(pos).getBlock().getMaterial().blocksMovement();
    }

    /** Shrinks the turn until the crosshair would still be on the target. */
    private double keepOn(EntityLivingBase target, double offset) {
        for (double angle = Math.abs(offset); angle > 0; angle--) {
            if (isOn(target, Math.signum(offset) * angle)) return Math.signum(offset) * angle;
        }
        return 0;
    }

    private double limit(EntityLivingBase target, double offset) {
        return stayOnTarget.get() ? keepOn(target, offset) : offset;
    }

    private boolean isOn(EntityLivingBase target, double offset) {
        // The hitbox without vanilla's extra 0.1 border, which leaves room for the target to move.
        return Look.meets(target.getEntityBoundingBox(), mc.thePlayer.getPositionEyes(1f), mc.thePlayer.rotationYaw + offset, mc.thePlayer.rotationPitch, reach());
    }

    @Override
    protected void onDisable() {
        if (tap < 0) KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), mc.currentScreen == null && Input.isHeld(mc.gameSettings.keyBindForward));
        tap = untilNext = 0;
        clickWaiting = sprintSent = sprintSpent = false;
        planned = leftover = turn = shown = shownBefore = 0;
        decidedFor = attacked = null;
    }
}
