package dev.claudeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A key of its own for one part of a module, as a code of {@link dev.claudeclient.util.Keys}. 0 is none. */
public final class KeySetting extends Setting<Integer> {
    private boolean pressed;

    public KeySetting(String name) {
        this(name, 0);
    }

    public KeySetting(String name, int defaultKey) {
        super(name, defaultKey);
    }

    /** Called when the key goes down in the game while the module is active. */
    public void press() {
        pressed = true;
    }

    /** Whether the key went down since the last call. */
    public boolean takePress() {
        boolean was = pressed;
        pressed = false;
        return was;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        set(json.getAsInt());
    }
}
