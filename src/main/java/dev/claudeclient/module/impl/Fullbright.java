package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;

public final class Fullbright extends Module {
    private float previousGamma;

    public Fullbright() {
        super("Fullbright", Category.RENDER, "Lights up caves and nights.");
    }

    @Override
    protected void onEnable() {
        // Above 1 means options.txt was saved while this was on, so the real value is lost.
        previousGamma = Math.min(mc.gameSettings.gammaSetting, 1f);
        mc.gameSettings.gammaSetting = 100f;
    }

    @Override
    protected void onDisable() {
        mc.gameSettings.gammaSetting = previousGamma;
    }
}
