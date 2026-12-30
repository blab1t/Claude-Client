package dev.claudeclient.util;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

/**
 * Codes for everything that can be a hotkey: LWJGL key codes, mouse buttons as the game counts them (button - 100), and
 * the parts of controllers far below that. 0 is none.
 */
public final class Keys {
    private static final int MOUSE = -100;

    private Keys() {}

    public static int ofMouse(int button) {
        return MOUSE + button;
    }

    /** Whether it is held right now. Controllers also work in the background, so those only count while the game is in front. */
    public static boolean isDown(int code) {
        if (code == 0) return false;
        if (Pad.isCode(code)) return Display.isActive() && Controllers.isDown(code);
        return code < 0 ? Mouse.isButtonDown(code - MOUSE) : code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }

    public static String name(int code) {
        if (code == 0) return "None";
        if (Pad.isCode(code)) return Pad.name(code);
        if (code < 0) return code == MOUSE ? "Left mouse" : code == MOUSE + 1 ? "Right mouse" : code == MOUSE + 2 ? "Middle mouse" : "Mouse " + (code - MOUSE + 1);
        String name = code < Keyboard.KEYBOARD_SIZE ? Keyboard.getKeyName(code) : null;
        return name == null ? "Key " + code : name;
    }
}
