package dev.claudeclient.module.impl;

import dev.claudeclient.ClaudeClient;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Keys;
import dev.claudeclient.util.TimerAccess;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Changes the actual Minecraft game tick speed while the selected conditions hold. */
public final class Timer extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.01, 1.0, 2.0, 0.01, 0.1),
            "Game tick speed: 0.01–1.0 in 0.01 steps, then 1.1–2.0 in 0.1 steps.");
    private final BooleanSetting requireMouse = add(new BooleanSetting("Require mouse", false),
            "Only change speed while either mouse button is held.");
    private final BooleanSetting requireDamage = add(new BooleanSetting("Require damage", false),
            "Only change speed while the player is in the hurt animation.");
    private final BooleanSetting requireFalling = add(new BooleanSetting("Require falling", false),
            "Only change speed while falling and not standing on the ground.");

    public Timer() {
        super("Timer", Category.MOVEMENT, "Changes local game tick speed.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        TimerAccess.setSpeed(requestedSpeed());
    }

    private float requestedSpeed() {
        if (!isEnabled() || mc.thePlayer == null || mc.theWorld == null || normalUiContext() || toggleKeyDown()) return 1.0f;
        boolean allowed = (!requireMouse.get() || Mouse.isButtonDown(0) || Mouse.isButtonDown(1))
                && (!requireDamage.get() || mc.thePlayer.hurtTime > 0)
                && (!requireFalling.get() || !mc.thePlayer.onGround && mc.thePlayer.motionY < 0);
        return allowed ? speed.get().floatValue() : 1.0f;
    }

    /** Keep screens and their opening/toggle input responsive at normal tick speed. */
    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        TimerAccess.setSpeed(requestedSpeed());
    }

    private boolean normalUiContext() {
        if (mc.currentScreen != null || mc.thePlayer == null) return true;
        return isBindingDown(mc.gameSettings.keyBindInventory)
                || isBindingDown(mc.gameSettings.keyBindChat)
                || isBindingDown(mc.gameSettings.keyBindCommand)
                || Keyboard.isKeyDown(Keyboard.KEY_ESCAPE)
                || ClaudeClient.isOpenGuiKeyDown();
    }

    private static boolean isBindingDown(net.minecraft.client.settings.KeyBinding binding) {
        int code = binding.getKeyCode();
        return code < 0 ? Mouse.isButtonDown(code + 100) : code > 0 && Keyboard.isKeyDown(code);
    }

    private boolean toggleKeyDown() {
        return Keys.isDown(getKey());
    }

    @Override
    protected void onDisable() {
        TimerAccess.setSpeed(1.0f);
    }
}
