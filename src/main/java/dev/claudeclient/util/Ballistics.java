package dev.claudeclient.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityExpBottle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemExpBottle;
import net.minecraft.item.ItemFireball;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemSnowball;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Predicts projectile flight with the same numbers vanilla 1.8.9 uses. */
public final class Ballistics {
    private static final int MAX_TICKS = 200;
    private static final Vec3 ZERO = new Vec3(0, 0, 0);

    private Ballistics() {}

    public static final class Shot {
        public final String name;
        final Vec3 position, motion, thrust;
        final double drag, gravity;

        Shot(String name, Vec3 position, Vec3 motion, Vec3 thrust, double drag, double gravity) {
            this.name = name;
            this.position = position;
            this.motion = motion;
            this.thrust = thrust;
            this.drag = drag;
            this.gravity = gravity;
        }

        // ponytail: ignores the extra drag under water, add it if someone fights in lakes
        static Shot falling(String name, Vec3 position, Vec3 motion, double drag, double gravity) {
            return new Shot(name, position, motion, ZERO, drag, gravity);
        }

        /** Fireballs are pushed along their own direction and never drop, so the path is a straight line. */
        static Shot fireball(Vec3 position, Vec3 motion, Vec3 direction) {
            return new Shot("Fireball", position, motion, scale(direction.normalize(), 0.1), 0.95, 0);
        }

        Vec3 nextMotion(Vec3 current) {
            Vec3 pushed = scale(current.add(thrust), drag);
            return pushed.addVector(0, -gravity, 0);
        }
    }

    public static final class Path {
        public final List<Vec3> points = new ArrayList<>();
        /** The entity in the way, or null. */
        public Entity hitEntity;
        /** The side of the block it ends at, or null when it does not end at a block. */
        public EnumFacing side;
        /** Flight time until the end, in ticks. */
        public int ticks;

        public Vec3 end() {
            return points.get(points.size() - 1);
        }
    }

    /** A projectile already in the air, or null if the entity is none or has stopped. */
    public static Shot flying(Entity entity) {
        Vec3 position = new Vec3(entity.posX, entity.posY, entity.posZ);
        Vec3 motion = new Vec3(entity.motionX, entity.motionY, entity.motionZ);
        if (entity instanceof EntityFireball) {
            EntityFireball ball = (EntityFireball) entity;
            // A deflected fireball gets a new motion from the server but keeps its old acceleration here.
            Vec3 thrust = new Vec3(ball.accelerationX, ball.accelerationY, ball.accelerationZ);
            Vec3 direction = motion.lengthVector() > 0.01 ? motion : thrust;
            // Written so that a NaN direction, which broken spawn packets cause, also counts as stopped.
            return direction.lengthVector() > 1e-4 ? Shot.fireball(position, motion, direction) : null;
        }
        boolean stopped = entity.ticksExisted > 2 && entity.posX == entity.prevPosX && entity.posY == entity.prevPosY && entity.posZ == entity.prevPosZ;
        if (stopped) return null;
        if (entity instanceof EntityArrow) return Shot.falling("Arrow", position, motion, 0.99, 0.05);
        if (entity instanceof EntityEnderPearl) return Shot.falling("Pearl", position, motion, 0.99, 0.03);
        if (entity instanceof EntityPotion) return Shot.falling("Potion", position, motion, 0.99, 0.05);
        if (entity instanceof EntityExpBottle) return Shot.falling("Bottle", position, motion, 0.99, 0.07);
        if (entity instanceof EntityThrowable) return Shot.falling("Projectile", position, motion, 0.99, 0.03);
        return null;
    }

    /** What the player would shoot right now with the held item, or null. */
    public static Shot held(EntityPlayer player, float partialTicks) {
        ItemStack stack = player.getHeldItem();
        if (stack == null) return null;
        Item item = stack.getItem();
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks + player.getEyeHeight();
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
        Vec3 eyes = new Vec3(x, y, z);
        if (item instanceof ItemFireball) {
            Vec3 look = look(player.rotationYaw, player.rotationPitch, 0);
            return Shot.fireball(eyes, ZERO, look);
        }
        double yaw = Math.toRadians(player.rotationYaw);
        Vec3 hand = eyes.addVector(-Math.cos(yaw) * 0.16, -0.1, -Math.sin(yaw) * 0.16);
        if (item instanceof ItemBow) {
            if (!player.isUsingItem()) return null;
            double pull = player.getItemInUseDuration() / 20.0;
            pull = Math.min(1, (pull * pull + pull * 2) / 3);
            return pull < 0.1 ? null : Shot.falling("Arrow", hand, scale(look(player.rotationYaw, player.rotationPitch, 0), pull * 3), 0.99, 0.05);
        }
        if (item instanceof ItemSnowball || item instanceof ItemEgg || item instanceof ItemEnderPearl) {
            return Shot.falling("Projectile", hand, scale(look(player.rotationYaw, player.rotationPitch, 0), 1.5), 0.99, 0.03);
        }
        if (item instanceof ItemPotion && ItemPotion.isSplash(stack.getMetadata())) {
            return Shot.falling("Potion", hand, scale(look(player.rotationYaw, player.rotationPitch, -20), 0.5), 0.99, 0.05);
        }
        if (item instanceof ItemExpBottle) {
            return Shot.falling("Bottle", hand, scale(look(player.rotationYaw, player.rotationPitch, -20), 0.7), 0.99, 0.07);
        }
        if (item instanceof ItemFishingRod && player.fishEntity == null) {
            // Hooks lose 0.04 before drag instead of after it.
            return Shot.falling("Hook", hand, scale(look(player.rotationYaw, player.rotationPitch, 0), 1.5), 0.92, 0.04 * 0.92);
        }
        return null;
    }

    /** Vanilla's throwing direction. The pitch offset only lifts the vertical part, as for potions. */
    private static Vec3 look(float yaw, float pitch, float lift) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(Math.toRadians(pitch + lift)), Math.cos(y) * Math.cos(p)).normalize();
    }

    /**
     * Follows a shot until it hits something.
     *
     * @param margin extra size around entities, on top of vanilla's 0.3
     */
    public static Path trace(World world, Shot shot, double margin) {
        Path path = new Path();
        Vec3 position = shot.position, motion = shot.motion;
        double grow = 0.3 + margin;
        // Not looked up by area: whoever was there before their chunk arrived, like the own player after a teleport,
        // is missing from vanilla's area lists until they walk into the next chunk.
        Map<Entity, AxisAlignedBB> targets = new HashMap<>();
        // Whoever it starts at, usually the shooter, can only be hit by it coming back.
        Set<Entity> leaving = new HashSet<>();
        for (Entity entity : world.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase) || !entity.canBeCollidedWith()) continue;
            AxisAlignedBB box = entity.getEntityBoundingBox().expand(grow, grow, grow);
            targets.put(entity, box);
            if (box.isVecInside(position)) leaving.add(entity);
        }
        path.points.add(position);
        for (int tick = 1; tick <= MAX_TICKS; tick++) {
            Vec3 next = position.add(motion);
            if (next.yCoord < -10 || !isLoaded(world, next)) break;
            MovingObjectPosition block = world.rayTraceBlocks(position, next, false, true, false);
            Vec3 end = block == null ? next : block.hitVec;
            double nearest = Double.MAX_VALUE;
            AxisAlignedBB way = new AxisAlignedBB(position.xCoord, position.yCoord, position.zCoord, end.xCoord, end.yCoord, end.zCoord);
            for (Map.Entry<Entity, AxisAlignedBB> target : targets.entrySet()) {
                AxisAlignedBB box = target.getValue();
                boolean inside = box.isVecInside(position);
                if (!inside) leaving.remove(target.getKey());
                if (leaving.contains(target.getKey()) || !box.intersectsWith(way)) continue;
                MovingObjectPosition hit = box.calculateIntercept(position, end);
                Vec3 at = hit != null ? hit.hitVec : inside ? position : null;
                if (at != null && position.squareDistanceTo(at) < nearest) {
                    nearest = position.squareDistanceTo(at);
                    path.hitEntity = target.getKey();
                    next = at;
                }
            }
            path.ticks = tick;
            path.points.add(path.hitEntity != null ? next : end);
            if (path.hitEntity == null && block != null) path.side = block.sideHit;
            if (path.hitEntity != null || block != null) break;
            position = next;
            motion = shot.nextMotion(motion);
        }
        return path;
    }

    /** The sky above the world counts as loaded: arrows shot up there come back. */
    private static boolean isLoaded(World world, Vec3 at) {
        return world.isBlockLoaded(new BlockPos(at.xCoord, Math.max(0, Math.min(255, at.yCoord)), at.zCoord), false);
    }

    static Vec3 scale(Vec3 v, double factor) {
        return new Vec3(v.xCoord * factor, v.yCoord * factor, v.zCoord * factor);
    }
}
