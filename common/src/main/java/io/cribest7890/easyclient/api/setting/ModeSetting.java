package io.cribest7890.easyclient.api.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;

public final class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String name, String description, String defaultMode, String... modes) {
        super(name, description, defaultMode);

        List<String> available = new ArrayList<>();
        if (defaultMode != null && !defaultMode.isBlank()) {
            available.add(defaultMode);
        }
        if (modes != null) {
            for (String mode : modes) {
                if (mode != null && !mode.isBlank() && !available.contains(mode)) {
                    available.add(mode);
                }
            }
        }
        if (available.isEmpty()) {
            available.add("Default");
        }

        this.modes = List.copyOf(available);
        set(defaultMode == null || defaultMode.isBlank() ? this.modes.get(0) : defaultMode);
    }

    public List<String> modes() {
        return modes;
    }

    public void cycle() {
        int index = modes.indexOf(get());
        set(modes.get((index + 1) % modes.size()));
    }

    public void cycleBack() {
        int index = modes.indexOf(get());
        set(modes.get((index - 1 + modes.size()) % modes.size()));
    }

    @Override
    protected String coerce(String value) {
        if (value == null) {
            return modes.get(0);
        }

        for (String mode : modes) {
            if (mode.equalsIgnoreCase(value)) {
                return mode;
            }
        }
        return modes.get(0);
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
