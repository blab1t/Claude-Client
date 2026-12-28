package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;

/** Disables the vanilla camera roll while the module is active. */
public final class NoHurtCam extends Module {
    private static NoHurtCam instance;

    public NoHurtCam() {
        super("NoHurtCam", Category.PLAYER, "Stops the camera from shaking when you take damage.");
        instance = this;
    }

    /** Called by the EntityRenderer transformer; preserve vanilla behavior while disabled. */
    public static float cameraRoll(float vanillaAmount) {
        NoHurtCam module = instance;
        return module != null && module.isActive() ? 0.0f : vanillaAmount;
    }
}
