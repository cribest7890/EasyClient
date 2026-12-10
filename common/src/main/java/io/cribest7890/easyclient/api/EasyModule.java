package io.cribest7890.easyclient.api;

import io.cribest7890.easyclient.api.event.AttackEntityEvent;
import io.cribest7890.easyclient.api.event.ChatReceiveEvent;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.event.MouseInputEvent;
import io.cribest7890.easyclient.api.event.MouseMoveEvent;
import io.cribest7890.easyclient.api.event.MouseScrollEvent;
import io.cribest7890.easyclient.api.setting.Setting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public abstract class EasyModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/Module");

    private String id = "unknown";
    private String name = "Unnamed";
    private String description = "";
    private String author = "Unknown";
    private String version = "1.0.0";
    private ModuleCategory category = ModuleCategory.UTILITY;
    private boolean enabled;
    private boolean external;

    private final List<Setting<?>> settings = new CopyOnWriteArrayList<>();
    private Runnable changeListener = () -> {
    };

    protected EasyModule() {
    }

    protected EasyModule(String id, String name, String description, ModuleCategory category) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.description = description == null ? "" : description;
        this.category = category == null ? ModuleCategory.UTILITY : category;
    }

    public final void applyMetadata(String id, String name, String description, String author, String version, ModuleCategory category) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.description = description == null ? "" : description;
        this.author = author == null || author.isBlank() ? "Unknown" : author;
        this.version = version == null || version.isBlank() ? "1.0.0" : version;
        this.category = category == null ? ModuleCategory.UTILITY : category;
    }

    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final String description() {
        return description;
    }

    public final String author() {
        return author;
    }

    public final String version() {
        return version;
    }

    public final ModuleCategory category() {
        return category;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }

        this.enabled = enabled;
        try {
            if (enabled) {
                onEnable();
            } else {
                onDisable();
            }
        } catch (Throwable throwable) {
            LOGGER.error("Module {} failed while changing state to {}", id, enabled, throwable);
        }
        notifyChanged();
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    public final boolean isExternal() {
        return external;
    }

    public final void setExternal(boolean external) {
        this.external = external;
    }

    public final <S extends Setting<?>> S addSetting(S setting) {
        Objects.requireNonNull(setting, "setting");
        settings.add(setting);
        setting.onChange(value -> notifyChanged());
        return setting;
    }

    public final List<Setting<?>> settings() {
        return List.copyOf(settings);
    }

    public final Optional<Setting<?>> setting(String settingName) {
        if (settingName == null) {
            return Optional.empty();
        }

        for (Setting<?> setting : settings) {
            if (setting.name().equalsIgnoreCase(settingName)) {
                return Optional.of(setting);
            }
        }
        return Optional.empty();
    }

    public final void setChangeListener(Runnable changeListener) {
        this.changeListener = changeListener == null ? () -> {
        } : changeListener;
    }

    protected final void notifyChanged() {
        try {
            changeListener.run();
        } catch (Throwable throwable) {
            LOGGER.error("Module {} change listener failed", id, throwable);
        }
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    public void onClientTick(ClientTickEvent event) {
    }

    public void onHudRender(HudRenderEvent event) {
    }

    public void onKeyInput(KeyInputEvent event) {
    }

    public void onMouseInput(MouseInputEvent event) {
    }

    public void onMouseMove(MouseMoveEvent event) {
    }

    public void onMouseScroll(MouseScrollEvent event) {
    }

    public void onChatReceive(ChatReceiveEvent event) {
    }

    public void onAttackEntity(AttackEntityEvent event) {
    }
}
