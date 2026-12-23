package dev.claudeclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A short message at the top of the game screen. */
public final class Toast {
    private static final float SLIDE = 0.2f, Y = 40;

    private static volatile String message;
    /** Seconds the message has been on the screen. */
    private static volatile float age;
    private long lastFrame;

    /** Works from any thread. The message waits until the player is in a world with no screen in front of it. */
    public static void show(String text) {
        age = 0;
        message = text;
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        String text = message;
        if (text == null || event.type != RenderGameOverlayEvent.ElementType.TEXT) return;
        if (age == 0 && Minecraft.getMinecraft().currentScreen != null) return;
        long now = System.nanoTime();
        // The first frames in a world hang. The player has not seen anything in that time.
        age += Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        float time = 1.5f + text.length() * 0.05f, in = Math.min(1, Math.min(age, time - age) / SLIDE);
        if (in < 0) {
            message = null;
            return;
        }
        Render2D ui = Render2D.OVERLAY;
        ui.begin();
        ui.pill(text, ui.screenWidth() / 2, Y - (Y + 14) * (1 - in) * (1 - in), 0.5f, Theme.ACCENT);
        ui.end();
    }
}
