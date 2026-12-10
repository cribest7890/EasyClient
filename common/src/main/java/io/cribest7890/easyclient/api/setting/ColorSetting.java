package io.cribest7890.easyclient.api.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int defaultValue) {
        super(name, description, defaultValue);
    }

    public int getColor() {
        return get();
    }

    public int getAlpha() {
        return (get() >>> 24) & 0xFF;
    }

    public int getRed() {
        return (get() >>> 16) & 0xFF;
    }

    public int getGreen() {
        return (get() >>> 8) & 0xFF;
    }

    public int getBlue() {
        return get() & 0xFF;
    }

    public String getHex() {
        return String.format("#%08X", get());
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        set(json.getAsInt());
    }

    @Override
    public void setFromString(String value) {
        try {
            String normalized = value == null ? "" : value.trim();
            if (normalized.startsWith("#")) {
                normalized = normalized.substring(1);
            } else if (normalized.startsWith("0x") || normalized.startsWith("0X")) {
                normalized = normalized.substring(2);
            }

            if (normalized.isEmpty() || normalized.length() > 8) {
                throw invalid(value);
            }

            long parsed = Long.parseLong(normalized, 16);
            if (normalized.length() <= 6) {
                parsed |= 0xFF000000L;
            }
            set((int) parsed);
        } catch (RuntimeException exception) {
            throw invalid(value);
        }
    }
}
