package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.util.Input;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** Reduces the vanilla jump input cooldown to one game tick while jump is held. */
public final class NoJumpDelay extends Module {
    public NoJumpDelay() {
        super("NoJumpDelay", Category.MOVEMENT, "Reduces the jump input delay to one tick while held.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.currentScreen != null) return;
        if (Input.isHeld(mc.gameSettings.keyBindJump)) {
            ReflectionHelper.setPrivateValue(EntityLivingBase.class, mc.thePlayer, 1, "jumpTicks", "field_70773_bE");
        }
    }
}
