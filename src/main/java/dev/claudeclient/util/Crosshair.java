package dev.claudeclient.util;

import net.minecraft.entity.Entity;

import java.util.function.Predicate;

/** Lets a module take entities out of what the crosshair can hit. See {@link dev.claudeclient.core.CrosshairTransformer}. */
public final class Crosshair {
    public static Predicate<Entity> ignored = entity -> false;

    private Crosshair() {}

    /** Called by the game for every entity in front of the player. */
    public static boolean canHit(boolean hittable, Entity entity) {
        return hittable && !ignored.test(entity);
    }
}
