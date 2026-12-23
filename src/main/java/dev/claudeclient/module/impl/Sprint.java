package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.util.Input;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class Sprint extends Module {
    public Sprint() {
        super("Sprint", Category.MOVEMENT, "Holds the sprint key for you.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START && mc.currentScreen == null) Input.hold(mc.gameSettings.keyBindSprint, true);
    }

    @Override
    protected void onDisable() {
        Input.hold(mc.gameSettings.keyBindSprint, false);
    }
}
