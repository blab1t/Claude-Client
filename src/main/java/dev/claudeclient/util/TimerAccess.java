package dev.claudeclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Timer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** Access to Minecraft's private tick timer in the 1.8.9 client. */
public final class TimerAccess {
    private TimerAccess() {}

    public static void setSpeed(float speed) {
        Timer timer = ReflectionHelper.getPrivateValue(Minecraft.class, Minecraft.getMinecraft(), "timer", "field_71428_T");
        if (timer != null) timer.timerSpeed = speed;
    }
}
