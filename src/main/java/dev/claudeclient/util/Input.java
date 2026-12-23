package dev.claudeclient.util;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public final class Input {
    private Input() {}

    /** Whether the player really holds the key, whatever a module did to the key binding. */
    public static boolean isHeld(KeyBinding binding) {
        int code = binding.getKeyCode();
        return code < 0 ? Mouse.isButtonDown(code + 100) : code != 0 && Keyboard.isKeyDown(code);
    }

    /** Holds or lets go of a key for the player. KeyBinding.setKeyBindState does nothing for keys nobody bound. */
    public static void hold(KeyBinding binding, boolean down) {
        ReflectionHelper.setPrivateValue(KeyBinding.class, binding, down, "pressed", "field_74513_e");
    }

    /** Whether a click on this key is already waiting for the current tick. */
    public static boolean isQueued(KeyBinding binding) {
        int clicks = ReflectionHelper.getPrivateValue(KeyBinding.class, binding, "pressTime", "field_151474_i");
        return clicks > 0;
    }
}
