package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class Sprint extends Module {
    public Sprint() {
        super("Sprint", Category.MOVEMENT, "Holds the sprint key for you.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START && mc.currentScreen == null) hold(true);
    }

    @Override
    protected void onDisable() {
        hold(false);
    }

    private void hold(boolean down) {
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), down);
    }
}
