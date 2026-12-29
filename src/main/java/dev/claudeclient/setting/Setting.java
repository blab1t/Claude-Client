package dev.claudeclient.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
    public final String name;
    private String description = "";
    private final T defaultValue;
    private T value;
    private BooleanSupplier shown = () -> true;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    /** A short sentence for the player. The GUI shows it when the setting is clicked. */
    public final String getDescription() {
        return description;
    }

    public final void setDescription(String description) {
        this.description = description;
    }

    /** Hides the setting in the GUI while it does nothing, for example because another mode is selected. */
    public final void showWhen(BooleanSupplier shown) {
        this.shown = shown;
    }

    public final boolean isShown() {
        return shown.getAsBoolean();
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
