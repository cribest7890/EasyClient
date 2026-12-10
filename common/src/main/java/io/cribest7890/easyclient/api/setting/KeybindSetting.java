package io.cribest7890.easyclient.api.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;

public final class KeybindSetting extends Setting<Integer> {
    public KeybindSetting(String name, String description, int defaultKey) {
        super(name, description, defaultKey);
    }

    public String getKeyName() {
        try {
            return InputConstants.Type.KEYBOARD.getOrCreate(get()).getDisplayName().getString();
        } catch (Throwable ignored) {
            return "Key " + get();
        }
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
            set(Integer.parseInt(value.trim()));
            return;
        } catch (RuntimeException ignored) {
        }

        try {
            set(InputConstants.getKey(value.trim()).getValue());
        } catch (Throwable exception) {
            throw invalid(value);
        }
    }
}
