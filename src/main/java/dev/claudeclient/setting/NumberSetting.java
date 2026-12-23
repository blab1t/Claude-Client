package dev.claudeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class NumberSetting extends Setting<Double> {
    public final double min, max, step;

    public NumberSetting(String name, double defaultValue, double min, double max, double step) {
        super(name, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    /** Snaps to the step and clamps to the range. */
    @Override
    protected Double sanitize(Double value) {
        if (value.isNaN()) throw new IllegalArgumentException(name + " is not a number");
        double clamped = Math.max(min, Math.min(max, value));
        double snapped = Math.min(max, min + Math.round((clamped - min) / step) * step);
        // Hides floating point noise such as 0.30000000000000004.
        return BigDecimal.valueOf(snapped).setScale(6, RoundingMode.HALF_UP).doubleValue();
    }

    public String format() {
        return BigDecimal.valueOf(get()).stripTrailingZeros().toPlainString();
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        set(json.getAsDouble());
    }
}
