package dev.claudeclient.util;

import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public final class Input {
    private Input() {}

    /** Whether the player really holds the key, whatever a module did to the key binding. */
    public static boolean isHeld(KeyBinding binding) {
        int code = binding.getKeyCode();
        return code < 0 ? Mouse.isButtonDown(code + 100) : code != 0 && Keyboard.isKeyDown(code);
    }
}
