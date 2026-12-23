package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Draw3D;
import dev.claudeclient.util.HumanAim;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.Players;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** Helps the crosshair onto an enemy. The movement itself comes from {@link HumanAim}. */
public final class AimAssist extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", 4.5, 3, 8, 0.1),
            "How far away an enemy can be, in blocks.");
    private final NumberSetting view = add(new NumberSetting("Field of view", 70, 10, 180, 5),
            "Only helps with enemies inside this angle around your crosshair.");
    private final NumberSetting speed = add(new NumberSetting("Speed", 5, 1, 10, 0.5),
            "How quick each movement is.");
    private final NumberSetting strength = add(new NumberSetting("Strength %", 50, 10, 100, 5),
            "How much of the way each movement covers. The rest is up to you.");
    private final NumberSetting vertical = add(new NumberSetting("Up and down %", 40, 0, 100, 5),
            "How much it helps up and down, compared to sideways.");
    private final NumberSetting reaction = add(new NumberSetting("Reaction (ms)", 130, 0, 500, 10),
            "How long it takes to notice a new enemy or a mistake.");
    private final NumberSetting overaim = add(new NumberSetting("Overaim %", 20, 0, 100, 5),
            "How often a movement goes too far and has to be corrected.");
    private final NumberSetting overaimBy = add(new NumberSetting("Overaim by %", 15, 5, 60, 5),
            "How much too far it goes then, on average.");
    private final NumberSetting shake = add(new NumberSetting("Shake %", 50, 0, 200, 10),
            "How much the hand trembles. 100 is natural.");
    private final BooleanSetting wander = add(new BooleanSetting("Moving aim point", true),
            "Drifts around on the body instead of always aiming at the same spot.");
    private final BooleanSetting onTarget = add(new BooleanSetting("Help on target", false),
            "Keeps helping while your crosshair is already on the enemy.");
    private final BooleanSetting attacking = add(new BooleanSetting("Only attacking", true),
            "Only helps while you hold or click attack.");
    private final BooleanSetting moving = add(new BooleanSetting("Only moving mouse", false),
            "Only helps while you move the mouse yourself.");
    private final BooleanSetting notMining = add(new BooleanSetting("Not while mining", true),
            "Lets go once you break a block for half a second.");
    private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapons only", true),
            "Only helps while you hold a sword or an axe.");
    private final BooleanSetting mobs = add(new BooleanSetting("Also mobs", true),
            "Helps with zombies and other mobs too, not only with players.");
    private final BooleanSetting silent = add(new BooleanSetting("Silent", false),
            "Only the server sees the aim move, and your hits go there. Your own screen stays still.");

    private final Random random = new Random();
    private final HumanAim aim = new HumanAim(random);
    private EntityLivingBase target;
    /** Parts of a mouse count that could not be turned yet. */
    private double owedYaw, owedPitch;
    /** How far the server's view is away from the real one while silent. */
    private double silentYaw, silentPitch;
    /** Where on the body to aim, mostly between -1 and 1. */
    private double driftSide, driftUp;
    /** Milliseconds of the last frame, attack, own mouse movement, and moment without mining. */
    private double lastFrame, lastAttack, lastMove, lastIdle;
    /** Degrees the player recently pulled away from the target. */
    private double pulledAway, pausedUntil;

    public AimAssist() {
        super("AimAssist", Category.COMBAT, "Helps your crosshair onto enemies like a hand would.");
    }

    /** Turns right before the frame is drawn, which is also when vanilla applies the mouse. */
    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.theWorld == null || mc.thePlayer == null) return;
        double now = now();
        watchPlayer(now);
        if (silent.get() || !aimFrom(now, mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch, event.renderTickTime)) return;
        owedYaw += aim.yaw;
        owedPitch += aim.pitch * vertical.get() / 100;
        double yaw = Look.snap(owedYaw), pitch = Look.snap(owedPitch);
        Look.turn(yaw, pitch);
        owedYaw -= yaw;
        owedPitch -= pitch;
    }

    /** Before the modules that click, so that they go by the view the server gets. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.theWorld == null || mc.thePlayer == null) return;
        if (!silent.get()) {
            silentYaw = silentPitch = 0;
            return;
        }
        double now = now(), yaw = mc.thePlayer.rotationYaw, pitch = mc.thePlayer.rotationPitch;
        if (!aimFrom(now, yaw + silentYaw, pitch + silentPitch, 1)) {
            if (Math.hypot(silentYaw, silentPitch) < 0.5) {
                silentYaw = silentPitch = 0;
                return;
            }
            // Nobody left to aim at: back to the real view with the same kind of movement.
            aim.strength = 1;
            aim.move(now, yaw + silentYaw, pitch + silentPitch, yaw, pitch, false);
        }
        silentYaw += aim.yaw;
        silentPitch += aim.pitch * vertical.get() / 100;
        Look.turnSilently(Look.snap(silentYaw), Look.snap(silentPitch));
        mc.entityRenderer.getMouseOver(1);
    }

    /** Lets {@link #aim} decide on the next turn. Returns false when there is nothing to help with. */
    private boolean aimFrom(double now, double yaw, double pitch, float partialTicks) {
        Vec3 eyes = mc.thePlayer.getPositionEyes(partialTicks);
        EntityLivingBase found = mayHelp(now) ? findTarget(eyes) : null;
        if (found != target) {
            target = found;
            aim.notice(now);
        }
        if (target == null) return false;

        AxisAlignedBB box = Draw3D.box(target, partialTicks);
        double height = box.maxY - box.minY;
        Vec3 point = new Vec3((box.minX + box.maxX) / 2, box.minY + height * (0.7 + 0.12 * driftUp), (box.minZ + box.maxZ) / 2);
        double[] to = Look.angles(eyes, point);
        double halfWidth = Math.toDegrees(Math.atan((box.maxX - box.minX) / 2 / Math.max(0.5, eyes.distanceTo(point))));
        to[0] += driftSide * halfWidth * 0.5;

        aim.speed = speed.get();
        aim.strength = strength.get() / 100;
        aim.reaction = reaction.get();
        aim.overaimChance = overaim.get() / 100;
        aim.overaimBy = overaimBy.get() / 100;
        aim.shake = shake.get() / 100;
        boolean resting = !onTarget.get() && Look.meets(box, eyes, yaw, pitch, range.get() + 1);
        aim.move(now, yaw, pitch, to[0], to[1], resting);
        if (!silent.get()) watchPull(now, MathHelper.wrapAngleTo180_double(to[0] - yaw), to[1] - pitch);
        return true;
    }

    private void watchPlayer(double now) {
        double seconds = Math.min(0.1, (now - lastFrame) / 1000);
        lastFrame = now;
        pulledAway *= Math.exp(-seconds / 0.15);
        driftSide = wander.get() ? drift(driftSide, seconds) : 0;
        driftUp = wander.get() ? drift(driftUp, seconds) : 0;
        if (Input.isHeld(mc.gameSettings.keyBindAttack)) lastAttack = now;
        if (mc.mouseHelper.deltaX != 0 || mc.mouseHelper.deltaY != 0) lastMove = now;
        if (!mc.playerController.getIsHittingBlock()) lastIdle = now;
    }

    /** A random walk that is pulled back to the middle (Ornstein-Uhlenbeck process). */
    private double drift(double value, double seconds) {
        return value * (1 - seconds / 1.2) + random.nextGaussian() * 0.6 * Math.sqrt(seconds);
    }

    /** Someone who moves the mouse away from the enemy wants to look elsewhere. */
    private void watchPull(double now, double leftYaw, double leftPitch) {
        double left = Math.hypot(leftYaw, leftPitch);
        if (left < 2) return;
        double away = -(mc.mouseHelper.deltaX * leftYaw - mc.mouseHelper.deltaY * leftPitch) / left * Look.step();
        pulledAway = Math.max(0, pulledAway + away);
        if (pulledAway < 3) return;
        pulledAway = 0;
        pausedUntil = now + 300;
    }

    private boolean mayHelp(double now) {
        if (mc.currentScreen != null || now < pausedUntil) return false;
        if (weaponOnly.get() && !Players.holdsWeapon()) return false;
        if (attacking.get() && now - lastAttack > 400) return false;
        if (moving.get() && now - lastMove > 150) return false;
        return !notMining.get() || now - lastIdle < 500;
    }

    /** The visible enemy closest to the crosshair. The current one is preferred, so it does not switch all the time. */
    private EntityLivingBase findTarget(Vec3 eyes) {
        EntityLivingBase best = null;
        double nearest = view.get() / 2;
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!Players.isTarget(entity, mobs.get()) || mc.thePlayer.getDistanceToEntity(entity) > range.get()) continue;
            double[] to = Look.angles(eyes, entity.getPositionVector().addVector(0, entity.height / 2, 0));
            double off = Math.hypot(MathHelper.wrapAngleTo180_double(to[0] - Look.realYaw()), to[1] - Look.realPitch());
            if (off > view.get() / 2) continue;
            if (entity == target) off *= 0.6;
            if (off > nearest || !mc.thePlayer.canEntityBeSeen(entity)) continue;
            nearest = off;
            best = (EntityLivingBase) entity;
        }
        return best;
    }

    private static double now() {
        return System.nanoTime() / 1e6;
    }

    @Override
    protected void onDisable() {
        target = null;
        owedYaw = owedPitch = silentYaw = silentPitch = 0;
    }
}
