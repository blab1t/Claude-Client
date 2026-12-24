package dev.claudeclient.module.impl;

import dev.claudeclient.ClaudeClient;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.TimerAccess;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Applies actual game tick speed, returning to normal speed for item use and block placement. */
public final class Stasis extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.01, 1.0, 2.0, 0.01, 0.1),
            "Game tick speed: 0.01–1.0 in 0.01 steps, then 1.1–2.0 in 0.1 steps.");

    public Stasis() {
        super("Stasis", Category.MOVEMENT, "Changes game speed while keeping item-use and placement at normal speed.");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        TimerAccess.setSpeed(requestedSpeed());
    }

    private float requestedSpeed() {
        if (!isEnabled()) {
            return 1.0f;
        }
        if (mc.thePlayer == null || mc.theWorld == null) {
            return 1.0f;
        }
        return normalContext() || toggleKeyDown() ? 1.0f : speed.get().floatValue();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        TimerAccess.setSpeed(requestedSpeed());
    }

    private boolean normalContext() {
        if (mc.currentScreen != null || mc.thePlayer == null || isBindingDown(mc.gameSettings.keyBindInventory)
                || isBindingDown(mc.gameSettings.keyBindChat) || isBindingDown(mc.gameSettings.keyBindCommand)
                || Keyboard.isKeyDown(Keyboard.KEY_ESCAPE) || ClaudeClient.isOpenGuiKeyDown()) return true;
        ItemStack held = mc.thePlayer.getHeldItem();
        boolean eating = mc.thePlayer.isUsingItem() && held != null && held.getItem() instanceof ItemFood;
        boolean using = isBindingDown(mc.gameSettings.keyBindUseItem) || Mouse.isButtonDown(1);
        boolean placing = using
                && held != null && held.getItem() instanceof ItemBlock;
        boolean openingBlock = using && mc.objectMouseOver != null
                && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
        return eating || placing || openingBlock;
    }

    private static boolean isBindingDown(net.minecraft.client.settings.KeyBinding binding) {
        int code = binding.getKeyCode();
        return code < 0 ? Mouse.isButtonDown(code + 100) : code > 0 && Keyboard.isKeyDown(code);
    }

    private boolean toggleKeyDown() {
        return getKey() > 0 && Keyboard.isKeyDown(getKey());
    }

    @Override
    protected void onDisable() {
        TimerAccess.setSpeed(1.0f);
    }
}
