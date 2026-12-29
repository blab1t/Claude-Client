package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Draw3D;
import dev.claudeclient.util.HumanAim;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.Players;
import dev.claudeclient.util.SilentAim;
import dev.claudeclient.util.TargetChoice;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Helps the crosshair onto an enemy. {@link TargetChoice} decides on whom, and {@link HumanAim} moves. */
public final class AimAssist extends Module {
    /** Blocks from the eyes to the closest point someone can hit. */
    private static final double REACH = 3;

    private final ModeSetting by = add(new ModeSetting("Target", "Angle", "Angle", "Distance", "Health", "Armor", "Smart"),
            "Whom it goes for: closest to your crosshair, closest to you, least health or least armor. Smart kills whoever it can kill soonest, and fights the one in the way until it gets there.");
    private final BooleanSetting stay = add(new BooleanSetting("Stay on target", true),
            "Keeps after the enemy you fight when you run past them, even behind you. Let go of attack to let go of them.");
    private final NumberSetting range = add(new NumberSetting("Range", 4.5, 3, 8, 0.1),
            "How far away an enemy can be, in blocks.");
    private final NumberSetting view = add(new NumberSetting("Field of view", 70, 10, 360, 5),
            "Only starts on enemies inside this angle around your crosshair. 360 is all around you.");
    private final NumberSetting speed = add(new NumberSetting("Speed", 5, 1, 15, 0.5),
            "How quick each movement is. Above 10 is faster than most people, so it is easier to notice.");
    private final NumberSetting strength = add(new NumberSetting("Strength %", 50, 10, 100, 5),
            "How much of the way each movement covers. The rest is up to you. Silent always goes all the way.");
    private final NumberSetting vertical = add(new NumberSetting("Up and down %", 40, 0, 100, 5),
            "How much it helps up and down, compared to sideways. Silent always helps fully.");
    private final NumberSetting reaction = add(new NumberSetting("Reaction (ms)", 130, 0, 500, 10),
            "How long it takes to notice a new enemy or a mistake.");
    private final NumberSetting overaim = add(new NumberSetting("Overaim %", 20, 0, 100, 5),
            "How often a movement goes too far and has to be corrected.");
    private final NumberSetting overaimBy = add(new NumberSetting("Overaim by %", 15, 5, 60, 5),
            "How much too far it goes then, on average.");
    private final NumberSetting flickOveraim = add(new NumberSetting("Flick overaim %", 45, 0, 100, 5),
            "How often a big, quick turn goes too far. Counts instead of Overaim % for those.");
    private final NumberSetting flickOveraimBy = add(new NumberSetting("Flick overaim by %", 25, 5, 80, 5),
            "How much too far flicks go then, on average. It also misses up or down a bit more. Stops growing at turns of 60 degrees.");
    private final NumberSetting flickFrom = add(new NumberSetting("Flick from (degrees)", 30, 10, 120, 5),
            "From about how far a turn counts as a flick. Varies every time.");
    private final NumberSetting shake = add(new NumberSetting("Shake %", 50, 0, 200, 10),
            "How much the hand trembles. 100 is natural.");
    private final NumberSetting curve = add(new NumberSetting("Curve %", 100, 0, 300, 10),
            "How far movements stray from a straight line, also up and down. Different every time. 100 is natural.");
    private final NumberSetting slowStart = add(new NumberSetting("Slow start %", 50, 0, 100, 5),
            "How gently movements speed up. Higher starts slower and is fastest later. Varies every time.");
    private final BooleanSetting wander = add(new BooleanSetting("Moving aim point", true),
            "Drifts around on the body instead of always aiming at the same spot.");
    private final BooleanSetting onTarget = add(new BooleanSetting("Help on target", false),
            "Keeps helping while your crosshair is already on the enemy. Silent always does.");
    private final BooleanSetting attacking = add(new BooleanSetting("Only attacking", true),
            "Only helps while you hold or click attack.");
    private final BooleanSetting moving = add(new BooleanSetting("Only moving mouse", false),
            "Only helps while you move the mouse yourself.");
    private final BooleanSetting notMining = add(new BooleanSetting("Not while mining", true),
            "Lets go once you break a block for half a second.");
    private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapons only", true),
            "Only helps while you hold a sword, an axe or a stick.");
    private final BooleanSetting mobs = add(new BooleanSetting("Also mobs", true),
            "Helps with zombies and other mobs too, not only with players.");
    private final BooleanSetting silent = add(new BooleanSetting("Silent", false),
            "Only the server sees the aim move, and your hits go there. Meanwhile your own mouse only moves your screen.");

    private final Random random = new Random();
    private final HumanAim aim = new HumanAim(random);
    private final TargetChoice<EntityLivingBase> choice = new TargetChoice<>(random);
    private EntityLivingBase target;
    /** Milliseconds of the last moment the target was visible. */
    private double lastSeen;
    /** Parts of a mouse count that could not be turned yet. */
    private double owedYaw, owedPitch;
    private final SilentAim server = new SilentAim(aim);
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
        owedPitch += aim.pitch;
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
            server.reset();
            return;
        }
        double now = now();
        server.look(mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch);
        if (aimFrom(now, server.yaw(), server.pitch(), 1)) server.turn();
        // Blocks have to land where the own screen points.
        else if (Input.isHeld(mc.gameSettings.keyBindUseItem)) server.reset();
        else server.giveBack(now);
        Look.turnSilently(Look.snap(server.offYaw()), Look.snap(server.offPitch()));
        mc.entityRenderer.getMouseOver(1);
    }

    /** Lets {@link #aim} decide on the next turn. Returns false when there is nothing to help with. */
    private boolean aimFrom(double now, double yaw, double pitch, float partialTicks) {
        Vec3 eyes = mc.thePlayer.getPositionEyes(partialTicks);
        EntityLivingBase found = mayHelp(now) ? choice.choose(by.get(), enemies(now, eyes), target, now) : null;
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
        aim.strength = silent.get() ? 1 : strength.get() / 100;
        aim.reaction = reaction.get();
        aim.overaimChance = overaim.get() / 100;
        aim.overaimBy = overaimBy.get() / 100;
        aim.flickChance = flickOveraim.get() / 100;
        aim.flickBy = flickOveraimBy.get() / 100;
        aim.flickFrom = flickFrom.get();
        aim.shake = shake.get() / 100;
        aim.curve = curve.get() / 100;
        aim.slowStart = slowStart.get() / 100;
        aim.vertical = silent.get() ? 1 : vertical.get() / 100;
        // Inside someone every direction hits, and which one leads to them changes all the time.
        boolean resting = box.isVecInside(eyes) || !silent.get() && !onTarget.get() && Look.meets(box, eyes, yaw, pitch, range.get() + 1);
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
        if (silent.get() && Input.isHeld(mc.gameSettings.keyBindUseItem) && !Players.holdsWeapon()) return false;
        if (weaponOnly.get() && !Players.holdsWeapon()) return false;
        if (attacking.get() && now - lastAttack > 400) return false;
        if (moving.get() && now - lastMove > 150) return false;
        return !notMining.get() || now - lastIdle < 500;
    }

    /** Everyone it may go for. The current target gets some leeway, so that it is not lost to a step back or a post. */
    private List<TargetChoice.Enemy<EntityLivingBase>> enemies(double now, Vec3 eyes) {
        List<TargetChoice.Enemy<EntityLivingBase>> enemies = new ArrayList<>();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!Players.isTarget(entity, mobs.get())) continue;
            boolean kept = entity == target && stay.get();
            if (mc.thePlayer.getDistanceToEntity(entity) > range.get() + (kept ? 1 : 0)) continue;
            double distance = Look.distance(eyes, entity.getEntityBoundingBox());
            // Whoever falls off a bridge is out of reach for good.
            if (distance > REACH && entity.posY < mc.thePlayer.posY - 1.5) continue;
            double[] to = Look.angles(eyes, entity.getPositionVector().addVector(0, entity.height / 2, 0));
            double angle = Math.hypot(MathHelper.wrapAngleTo180_double(to[0] - Look.realYaw()), to[1] - Look.realPitch());
            // Someone else has to be right at the crosshair to take over from an enemy who is behind the player now.
            if (kept) angle = Math.min(angle, 20);
            else if (view.get() < 360 && angle > view.get() / 2) continue;
            if (mc.thePlayer.canEntityBeSeen(entity)) {
                if (entity == target) lastSeen = now;
            } else if (!kept || now - lastSeen > 500) {
                continue;
            }
            EntityLivingBase enemy = (EntityLivingBase) entity;
            boolean open = distance < REACH + (kept ? 0.15 : 0) && (!by.is("Smart") || !isCovered(enemy, eyes));
            enemies.add(new TargetChoice.Enemy<>(enemy, angle, distance, Players.health(enemy), Players.protection(enemy), open));
        }
        return enemies;
    }

    /** Whether someone else would catch a hit meant for this enemy. */
    private static boolean isCovered(EntityLivingBase enemy, Vec3 eyes) {
        Vec3 chest = enemy.getPositionVector().addVector(0, enemy.height * 0.7, 0);
        for (Entity other : mc.theWorld.loadedEntityList) {
            if (other == enemy || other == mc.thePlayer || !other.canBeCollidedWith()) continue;
            AxisAlignedBB box = other.getEntityBoundingBox().expand(0.1, 0.1, 0.1);
            if (box.isVecInside(eyes) || box.calculateIntercept(eyes, chest) != null) return true;
        }
        return false;
    }

    private static double now() {
        return System.nanoTime() / 1e6;
    }

    @Override
    protected void onDisable() {
        target = null;
        owedYaw = owedPitch = 0;
        server.reset();
    }
}
