package dev.claudeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class NumberSetting extends Setting<Double> {
    public final double min, max, step;
    private final double split, lowerStep, upperStep;
    private final boolean piecewise;
    private String unit = "";
    private int decimals = -1;

    public NumberSetting(String name, double defaultValue, double min, double max, double step) {
        super(name, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
        this.split = Double.NaN;
        this.lowerStep = step;
        this.upperStep = step;
        this.piecewise = false;
    }

    /** A slider with a fine increment through {@code split} and a coarser increment above it. */
    public NumberSetting(String name, double defaultValue, double min, double split, double max,
                         double lowerStep, double upperStep) {
        super(name, defaultValue);
        if (!(min < split && split < max && lowerStep > 0 && upperStep > 0)) {
            throw new IllegalArgumentException("Invalid piecewise range for " + name);
        }
        this.min = min;
        this.max = max;
        this.step = lowerStep;
        this.split = split;
        this.lowerStep = lowerStep;
        this.upperStep = upperStep;
        this.piecewise = true;
        set(defaultValue);
    }

    /** Snaps to the step and clamps to the range. */
    @Override
    protected Double sanitize(Double value) {
        if (value.isNaN()) throw new IllegalArgumentException(name + " is not a number");
        double clamped = Math.max(min, Math.min(max, value));
        double snapped;
        if (piecewise && clamped > split) {
            snapped = split + Math.round((clamped - split) / upperStep) * upperStep;
        } else {
            double increment = piecewise ? lowerStep : step;
            snapped = min + Math.round((clamped - min) / increment) * increment;
        }
        snapped = Math.max(min, Math.min(max, snapped));
        // Hides floating point noise such as 0.30000000000000004.
        return BigDecimal.valueOf(snapped).setScale(6, RoundingMode.HALF_UP).doubleValue();
    }

    public String format() {
        BigDecimal value = BigDecimal.valueOf(get());
        if (decimals >= 0) return value.setScale(decimals, RoundingMode.HALF_UP).toPlainString() + unit;
        if (piecewise && get() >= split) return value.setScale(1, RoundingMode.HALF_UP).toPlainString();
        return value.stripTrailingZeros().toPlainString();
    }

    /** Shows the value with a fixed number of decimals and a unit, such as 1.50x. */
    public NumberSetting unit(String unit, int decimals) {
        this.unit = unit;
        this.decimals = decimals;
        return this;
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
