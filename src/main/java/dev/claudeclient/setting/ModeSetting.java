package dev.claudeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Arrays;
import java.util.List;

public final class ModeSetting extends Setting<String> {
    public final List<String> modes;

    public ModeSetting(String name, String defaultValue, String... modes) {
        super(name, defaultValue);
        this.modes = Arrays.asList(modes);
        sanitize(defaultValue);
    }

    @Override
    protected String sanitize(String value) {
        if (!modes.contains(value)) throw new IllegalArgumentException(name + " has no mode " + value);
        return value;
    }

    public boolean is(String mode) {
        return get().equals(mode);
    }

    public void cycle(int offset) {
        set(modes.get(Math.floorMod(modes.indexOf(get()) + offset, modes.size())));
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        set(json.getAsString());
    }
}
