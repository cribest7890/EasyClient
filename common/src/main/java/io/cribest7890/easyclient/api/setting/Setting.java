package io.cribest7890.easyclient.api.setting;

import com.google.gson.JsonElement;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public abstract class Setting<T> {
    private final String name;
    private final String description;
    private final T defaultValue;
    private final List<Consumer<T>> listeners = new CopyOnWriteArrayList<>();

    private T value;

    protected Setting(String name, String description, T defaultValue) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = description == null ? "" : description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public final String name() {
        return name;
    }

    public final String description() {
        return description;
    }

    public final T defaultValue() {
        return defaultValue;
    }

    public final T get() {
        return value;
    }

    public final void set(T newValue) {
        T coerced = coerce(newValue);
        if (Objects.equals(value, coerced)) {
            return;
        }

        value = coerced;
        for (Consumer<T> listener : listeners) {
            try {
                listener.accept(coerced);
            } catch (Throwable ignored) {
            }
        }
    }

    public final void reset() {
        set(defaultValue);
    }

    public final void onChange(Consumer<T> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    protected T coerce(T value) {
        return value;
    }

    protected final IllegalArgumentException invalid(String value) {
        return new IllegalArgumentException("Invalid value '" + value + "' for setting " + name);
    }

    public abstract JsonElement toJson();

    public abstract void fromJson(JsonElement json);

    public abstract void setFromString(String value);
}
