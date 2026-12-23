package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Players;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Extra knockback from sprinting or the enchantment follows the attacker's yaw. An attack reaches the server
 * before that tick's rotation does, so the turn is sent one tick early, while the target can be hurt again.
 */
public final class KbDisplace extends Module {
    private static final double REACH = 3;

    private final ModeSetting direction = add(new ModeSetting("Direction", "Void", "Void", "Left", "Right", "Random"));
    private final ModeSetting onFlat = add(new ModeSetting("Void mode on flat", "Random", "Off", "Left", "Right", "Random"));
    private final BooleanSetting edgesOnly = add(new BooleanSetting("Only near edges", false));
    private final NumberSetting edgeDistance = add(new NumberSetting("Edge distance", 4, 1, 8, 1));
    private final NumberSetting maxAngle = add(new NumberSetting("Max angle", 25, 5, 120, 1));
    private final BooleanSetting stayOnTarget = add(new BooleanSetting("Keep aim on target", true));
    private final NumberSetting voidRange = add(new NumberSetting("Void range", 6, 2, 12, 1));
    private final NumberSetting chance = add(new NumberSetting("Chance %", 80, 5, 100, 5));
    private final NumberSetting variation = add(new NumberSetting("Angle variation", 3, 0, 10, 0.5));

    private final Random random = new Random();
    /** Decided once per hit, not once per tick. */
    private boolean decided, use;
    private double wobble;
    private int side;

    private boolean turned;
    private float realYaw;

    public KbDisplace() {
        super("KB Displace", Category.COMBAT, "Turns slightly before a hit to steer the knockback.");
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player != mc.thePlayer || mc.currentScreen != null) return;
        if (mc.objectMouseOver == null || !(mc.objectMouseOver.entityHit instanceof EntityPlayer)) return;
        EntityPlayer target = (EntityPlayer) mc.objectMouseOver.entityHit;
        if (!Players.isEnemy(target)) return;
        if (target.hurtTime > 1) {
            decided = false;
            return;
        }
        boolean attacking = Input.isHeld(mc.gameSettings.keyBindAttack) || mc.thePlayer.isSwingInProgress;
        if (!attacking || knockbackLevel() == 0) return;
        if (!decided) {
            decided = true;
            use = random.nextInt(100) < chance.get();
            wobble = random.nextGaussian() * variation.get();
            side = random.nextBoolean() ? 1 : -1;
        }
        if (!use || edgesOnly.get() && !isNearEdge(target)) return;

        float offset = toMouseSteps(chooseOffset(target));
        if (offset == 0) return;
        // Turned for the whole tick, so movement is simulated with the same yaw the server gets.
        turned = true;
        realYaw = mc.thePlayer.rotationYaw;
        mc.thePlayer.rotationYaw += offset;
    }

    @SubscribeEvent
    public void onTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !turned) return;
        turned = false;
        if (mc.thePlayer == null) return;
        mc.thePlayer.rotationYaw = realYaw;
        mc.thePlayer.prevRotationYaw = realYaw;
    }

    private int knockbackLevel() {
        return EnchantmentHelper.getKnockbackModifier(mc.thePlayer) + (mc.thePlayer.isSprinting() ? 1 : 0);
    }

    private double chooseOffset(EntityPlayer target) {
        double max = maxAngle.get();
        if (direction.is("Void")) {
            double best = voidOffset(target);
            if (best != 0) return limit(target, clamp(best + wobble, max));
            // Straight ahead already ends in the void, or there is none and the player wants no turn then.
            if (voidScore(target, 0) > 0 || onFlat.is("Off")) return 0;
        }
        String way = direction.is("Void") ? onFlat.get() : direction.get();
        int sign = way.equals("Left") ? -1 : way.equals("Right") ? 1 : side;
        return limit(target, clamp(sign * max + wobble, max));
    }

    private static double clamp(double value, double max) {
        return Math.max(-max, Math.min(max, value));
    }

    /** The reachable turn that sends the target deepest into the void, 0 if turning does not help. */
    private double voidOffset(EntityPlayer target) {
        double best = 0;
        int bestScore = voidScore(target, 0);
        for (double angle = 3; angle <= maxAngle.get(); angle += 3) {
            for (int sign = -1; sign <= 1; sign += 2) {
                double offset = sign * angle;
                if (stayOnTarget.get() && !hitsTarget(target, offset)) continue;
                int score = voidScore(target, offset);
                if (score > bestScore) {
                    bestScore = score;
                    best = offset;
                }
            }
        }
        return best;
    }

    /** Follows the knockback away from the target. Void counts more the sooner it starts; walls end the path. */
    private int voidScore(EntityPlayer target, double offset) {
        double dx = target.posX - mc.thePlayer.posX, dz = target.posZ - mc.thePlayer.posZ;
        double distance = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
        double yaw = Math.toRadians(mc.thePlayer.rotationYaw + offset);
        // Vanilla: 0.4 away from the attacker, plus 0.5 per level along the attacker's yaw.
        double extra = 0.5 * knockbackLevel();
        double kx = dx / distance * 0.4 - Math.sin(yaw) * extra;
        double kz = dz / distance * 0.4 + Math.cos(yaw) * extra;
        double length = Math.max(0.01, Math.sqrt(kx * kx + kz * kz));

        int range = voidRange.get().intValue(), score = 0;
        for (int step = 1; step <= range; step++) {
            BlockPos feet = new BlockPos(target.posX + kx / length * step, target.posY + 0.1, target.posZ + kz / length * step);
            if (!mc.theWorld.isBlockLoaded(feet) || blocks(feet) || blocks(feet.up())) break;
            if (isVoid(feet)) score += range - step + 1;
        }
        return score;
    }

    /** Whether the void starts close to the target in any of eight directions, without a wall before it. */
    private boolean isNearEdge(EntityPlayer target) {
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            for (int step = 1; step <= edgeDistance.get(); step++) {
                BlockPos feet = new BlockPos(target.posX + Math.cos(angle) * step, target.posY + 0.1, target.posZ + Math.sin(angle) * step);
                if (!mc.theWorld.isBlockLoaded(feet) || blocks(feet) || blocks(feet.up())) break;
                if (isVoid(feet)) return true;
            }
        }
        return false;
    }

    private boolean isVoid(BlockPos feet) {
        for (BlockPos pos = feet.down(); pos.getY() >= 0; pos = pos.down()) {
            if (blocks(pos) || mc.theWorld.getBlockState(pos).getBlock().getMaterial().isLiquid()) return false;
        }
        return true;
    }

    private boolean blocks(BlockPos pos) {
        return mc.theWorld.getBlockState(pos).getBlock().getMaterial().blocksMovement();
    }

    /** With "Keep aim on target" on, shrinks the turn until the crosshair would still be on the hitbox. */
    private double limit(EntityPlayer target, double offset) {
        if (!stayOnTarget.get()) return offset;
        double sign = Math.signum(offset);
        for (double angle = Math.abs(offset); angle > 0; angle--) {
            if (hitsTarget(target, sign * angle)) return sign * angle;
        }
        return 0;
    }

    private boolean hitsTarget(EntityPlayer target, double offset) {
        Vec3 eyes = mc.thePlayer.getPositionEyes(1f);
        double yaw = Math.toRadians(mc.thePlayer.rotationYaw + offset), pitch = Math.toRadians(mc.thePlayer.rotationPitch);
        double flat = Math.cos(pitch);
        Vec3 end = eyes.addVector(-Math.sin(yaw) * flat * REACH, -Math.sin(pitch) * REACH, Math.cos(yaw) * flat * REACH);
        // The hitbox without vanilla's extra 0.1 border, which leaves room for the target to move.
        AxisAlignedBB box = target.getEntityBoundingBox();
        return box.isVecInside(eyes) || box.calculateIntercept(eyes, end) != null;
    }

    /** Rounds to a turn the player's mouse can actually make at their sensitivity. */
    private float toMouseSteps(double offset) {
        float f = mc.gameSettings.mouseSensitivity * 0.6f + 0.2f;
        float step = f * f * f * 8 * 0.15f;
        return MathHelper.floor_double(Math.abs(offset) / step) * step * (float) Math.signum(offset);
    }

    @Override
    protected void onDisable() {
        decided = false;
        turned = false;
    }
}
