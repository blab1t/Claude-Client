package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.Random;

/** After a click into the air, vanilla ignores the attack button for 10 ticks unless it is let go within the tick. */
public final class NoHitDelay extends Module {
    private static final int AFTER_MISS = 10;

    private final NumberSetting chance = add(new NumberSetting("Chance %", 100, 5, 100, 5),
            "How many of your misses get no delay. Without the module, every miss blocks your clicks for half a second.");

    private final Field delay = ReflectionHelper.findField(Minecraft.class, "leftClickCounter", "field_71429_W");
    private final Random random = new Random();

    public NoHitDelay() {
        super("No Hit Delay", Category.COMBAT, "Lets you hit again right after a miss.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) throws IllegalAccessException {
        if (event.phase != TickEvent.Phase.START || mc.currentScreen != null) return;
        // Only a new miss shows the full delay here, so each one is rolled once. Menus use a much higher number.
        if (delay.getInt(mc) == AFTER_MISS && random.nextInt(100) < chance.get()) delay.setInt(mc, 0);
    }
}
