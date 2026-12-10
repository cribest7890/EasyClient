package io.cribest7890.easyclient.api.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class StringSetting extends Setting<String> {
    private final int maxLength;

    public StringSetting(String name, String description, String defaultValue, int maxLength) {
        super(name, description, defaultValue == null ? "" : defaultValue);
        this.maxLength = Math.max(0, maxLength);
        set(get());
    }

    public int maxLength() {
        return maxLength;
    }

    @Override
    protected String coerce(String value) {
        String result = value == null ? "" : value;
        return result.length() <= maxLength ? result : result.substring(0, maxLength);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        set(json.getAsString());
    }

    @Override
    public void setFromString(String value) {
        set(value);
    }
}
