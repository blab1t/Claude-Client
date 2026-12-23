package dev.claudeclient.gui;

/** Every color the client draws with, as ARGB. */
public final class Theme {
    public static final int BACKDROP = 0x8A07080A;
    public static final int WINDOW = 0xF70F1115;
    public static final int CARD = 0xFF191C23;
    public static final int CARD_HOVER = 0xFF1E222A;
    public static final int CONTROL = 0xFF2C313B;
    public static final int PANEL = 0xE6111419;
    public static final int ACCENT = 0xFFFF7A45;
    public static final int GOOD = 0xFF4CC38A;
    public static final int ON_ACCENT = 0xFF14100E;
    public static final int TEXT = 0xFFF1F3F5;
    public static final int MUTED = 0xFF98A1AD;

    private Theme() {}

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
