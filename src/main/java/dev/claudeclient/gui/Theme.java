package dev.claudeclient.gui;

import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.setting.Setting;

import java.util.Arrays;
import java.util.List;

/**
 * Every color the client draws with, as ARGB. The player picks the settings below, the rest is mixed from them.
 * The colors can change at any time, so read them again for every frame.
 */
public final class Theme {
    static final ColorSetting accent = new ColorSetting("Accent", 0xFF7A45);
    static final ColorSetting background = new ColorSetting("Background", 0x0F1115);
    static final ColorSetting text = new ColorSetting("Text", 0xF1F3F5);
    static final NumberSetting opacity = new NumberSetting("Opacity %", 97, 40, 100, 1);
    static final List<Setting<?>> SETTINGS = Arrays.asList(accent, background, text, opacity);

    static final String[] PRESET_NAMES = {"Ember", "Ocean", "Violet", "Mint", "Rose", "Gold", "Mono", "Light"};
    /** Accent, background and text of each preset. */
    static final int[][] PRESETS = {
            {0xFF7A45, 0x0F1115, 0xF1F3F5}, {0x4D9DFF, 0x0C1219, 0xEEF4FA}, {0xA277FF, 0x121019, 0xF2F0F7}, {0x3DD6A3, 0x0D1413, 0xEDF5F2},
            {0xFF6B94, 0x161013, 0xF7F0F2}, {0xF5C04A, 0x14120D, 0xF6F3EA}, {0xE8E8E8, 0x101010, 0xF2F2F2}, {0xF26B3A, 0xF6F7F9, 0x1A1D23}
    };

    public static final int BACKDROP = 0x8A07080A;
    public static final int GOOD = 0xFF4CC38A;
    public static final int BAD = 0xFFFF5C5C;
    public static int WINDOW, CARD, CARD_HOVER, CONTROL, ACCENT, ON_ACCENT, TEXT, MUTED;

    static {
        accent.setDescription("Everything that is switched on.");
        background.setDescription("Panels and rows, here and on the game screen.");
        text.setDescription("Names and values. Everything gray is mixed from this and the background.");
        opacity.setDescription("Lower lets more of the game shine through the panels.");
        update();
    }

    private Theme() {}

    static void update() {
        int back = background.argb(0xFF);
        ACCENT = accent.argb(0xFF);
        TEXT = text.argb(0xFF);
        WINDOW = fade(back, opacity.get().floatValue() / 100);
        CARD = mix(back, TEXT, 0.045f);
        CARD_HOVER = mix(back, TEXT, 0.065f);
        CONTROL = mix(back, TEXT, 0.13f);
        MUTED = mix(back, TEXT, 0.6f);
        ON_ACCENT = isBright(ACCENT) ? 0xFF14100E : 0xFFFFFFFF;
    }

    private static boolean isBright(int rgb) {
        return (rgb >> 16 & 255) * 0.299 + (rgb >> 8 & 255) * 0.587 + (rgb & 255) * 0.114 > 130;
    }

    /** Index of the preset in use, or -1 for own colors. */
    static int preset() {
        for (int i = 0; i < PRESETS.length; i++) {
            if (accent.get() == PRESETS[i][0] && background.get() == PRESETS[i][1] && text.get() == PRESETS[i][2]) return i;
        }
        return -1;
    }

    static void usePreset(int index) {
        accent.set(PRESETS[index][0]);
        background.set(PRESETS[index][1]);
        text.set(PRESETS[index][2]);
    }

    /** Scales the opacity, factor between 0 and 1. */
    public static int fade(int argb, float factor) {
        return Math.round((argb >>> 24) * factor) << 24 | argb & 0xFFFFFF;
    }

    /** Blends from a to b, t between 0 and 1. */
    public static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 255, to = b >>> shift & 255;
            result |= Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }
}
