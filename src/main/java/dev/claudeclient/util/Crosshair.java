package dev.claudeclient.util;

import net.minecraft.entity.Entity;

import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** What the crosshair can hit. See {@link dev.claudeclient.core.CrosshairTransformer} and EntityBorderTransformer. */
public final class Crosshair {
    private static Predicate<Entity> ignored = entity -> false;

    /** Blocks added around an entity in which clicks still count as hits on it. */
    public static ToDoubleFunction<Entity> extraBorder = entity -> 0;

    private Crosshair() {}

    /** The crosshair passes an entity when any module says so. */
    public static void ignore(Predicate<Entity> which) {
        ignored = ignored.or(which);
    }

    /** Called by the game for every entity in front of the player. */
    public static boolean canHit(boolean hittable, Entity entity) {
        return hittable && !ignored.test(entity);
    }

    /** Called by the game for the size of an entity's border. The server in singleplayer keeps the normal one. */
    public static float border(float normal, Entity entity) {
        return entity.worldObj == null || !entity.worldObj.isRemote ? normal : normal + (float) extraBorder.applyAsDouble(entity);
    }
}
