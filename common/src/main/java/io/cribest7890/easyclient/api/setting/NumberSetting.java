package io.cribest7890.easyclient.api.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, defaultValue);
        this.min = Math.min(min, max);
        this.max = Math.max(min, max);
        this.step = Math.max(0.0D, step);
        set(defaultValue);
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public double step() {
        return step;
    }

    public int getInt() {
        return (int) Math.round(get());
    }

    public float getFloat() {
        return get().floatValue();
    }

    public double getDouble() {
        return get();
    }

    @Override
    protected Double coerce(Double value) {
        double result = value == null ? min : value;
        result = Math.max(min, Math.min(max, result));
        if (step > 0.0D) {
            result = Math.round(result / step) * step;
            result = Math.max(min, Math.min(max, result));
        }
        return result;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        set(json.getAsDouble());
    }

    @Override
    public void setFromString(String value) {
        try {
            set(Double.parseDouble(value.trim()));
        } catch (RuntimeException exception) {
            throw invalid(value);
        }
    }
}
