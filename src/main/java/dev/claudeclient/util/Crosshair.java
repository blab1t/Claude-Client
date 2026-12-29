package dev.claudeclient.util;

import net.minecraft.entity.Entity;

import java.util.function.Predicate;

/** Lets modules take entities out of what the crosshair can hit. See {@link dev.claudeclient.core.CrosshairTransformer}. */
public final class Crosshair {
    private static Predicate<Entity> ignored = entity -> false;

    private Crosshair() {}

    /** The crosshair passes an entity when any module says so. */
    public static void ignore(Predicate<Entity> which) {
        ignored = ignored.or(which);
    }

    /** Called by the game for every entity in front of the player. */
    public static boolean canHit(boolean hittable, Entity entity) {
        return hittable && !ignored.test(entity);
    }
}
