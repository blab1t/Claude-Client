package dev.claudeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** An opaque RGB color. */
public final class ColorSetting extends Setting<Integer> {
    /** Choices the GUI offers. Configs may hold any other color. */
    public static final int[] PALETTE = {
            0xFF5C5C, 0xFF7A45, 0xFFC145, 0x4CC38A, 0x3FD0E0, 0x4D8DFF, 0xA66BFF, 0xFF6BC1, 0xFFFFFF
    };

    public ColorSetting(String name, int rgb) {
        super(name, rgb);
    }

    @Override
    protected Integer sanitize(Integer rgb) {
        return rgb & 0xFFFFFF;
    }

    public int argb(int alpha) {
        return alpha << 24 | get();
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(String.format("#%06X", get()));
    }

    @Override
    public void fromJson(JsonElement json) {
        set(Integer.parseInt(json.getAsString().replace("#", ""), 16));
    }
}
