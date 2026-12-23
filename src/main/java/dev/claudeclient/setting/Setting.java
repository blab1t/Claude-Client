package dev.claudeclient.setting;

import com.google.gson.JsonElement;

public abstract class Setting<T> {
    public final String name;
    private final T defaultValue;
    private T value;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public final T get() {
        return value;
    }

    public final void set(T value) {
        this.value = sanitize(value);
    }

    public final void reset() {
        value = defaultValue;
    }

    /** Turns any input into a valid value, or throws IllegalArgumentException. */
    protected T sanitize(T value) {
        return value;
    }

    public abstract JsonElement toJson();

    /** May throw a RuntimeException on bad input; the caller then resets the setting. */
    public abstract void fromJson(JsonElement json);
}
