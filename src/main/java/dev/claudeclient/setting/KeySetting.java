package dev.claudeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

/** A key of its own for one part of a module, as an LWJGL key code. 0 is none. */
public final class KeySetting extends Setting<Integer> {
    public KeySetting(String name) {
        this(name, 0);
    }

    public KeySetting(String name, int defaultKey) {
        super(name, defaultKey);
    }

    /** Whether this event is the moment the key goes down. */
    public boolean isPressedIn(InputEvent.KeyInputEvent event) {
        return get() != 0 && Keyboard.getEventKey() == get() && Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent();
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
