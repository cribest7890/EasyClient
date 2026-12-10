package io.cribest7890.easyclient.module;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.AttackEntityEvent;
import io.cribest7890.easyclient.api.event.ChatReceiveEvent;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.event.EventBus;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.event.MouseInputEvent;
import io.cribest7890.easyclient.api.event.MouseMoveEvent;
import io.cribest7890.easyclient.api.event.MouseScrollEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ModuleManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/Modules");

    private final Map<String, EasyModule> modules = new ConcurrentHashMap<>();
    private final EventBus eventBus;

    private volatile Runnable changeListener = () -> {
    };

    public ModuleManager(EventBus eventBus) {
        this.eventBus = eventBus;
        eventBus.subscribe(ClientTickEvent.class, this::dispatchClientTick);
        eventBus.subscribe(HudRenderEvent.class, this::dispatchHudRender);
        eventBus.subscribe(KeyInputEvent.class, this::dispatchKeyInput);
        eventBus.subscribe(MouseInputEvent.class, this::dispatchMouseInput);
        eventBus.subscribe(MouseMoveEvent.class, this::dispatchMouseMove);
        eventBus.subscribe(MouseScrollEvent.class, this::dispatchMouseScroll);
        eventBus.subscribe(ChatReceiveEvent.class, this::dispatchChatReceive);
        eventBus.subscribe(AttackEntityEvent.class, this::dispatchAttackEntity);
    }

    public boolean register(EasyModule module) {
        if (module == null) {
            return false;
        }

        EasyModule existing = modules.putIfAbsent(module.id(), module);
        if (existing != null) {
            LOGGER.warn("Module id '{}' is already registered; skipping duplicate", module.id());
            return false;
        }

        module.setChangeListener(this::notifyChanged);
        LOGGER.debug("Registered module {} ({})", module.id(), module.name());
        return true;
    }

    public boolean unregister(String moduleId) {
        EasyModule module = modules.remove(moduleId);
        if (module == null) {
            return false;
        }

        if (module.isEnabled()) {
            module.setEnabled(false);
        }
        module.setChangeListener(null);
        eventBus.unsubscribeAll(module);
        LOGGER.debug("Unregistered module {}", moduleId);
        return true;
    }

    public Optional<EasyModule> getModule(String moduleId) {
        return Optional.ofNullable(modules.get(moduleId));
    }

    public List<EasyModule> modules() {
        return List.copyOf(modules.values());
    }

    public List<HudModule> hudModules() {
        return modules.values().stream()
                .filter(HudModule.class::isInstance)
                .map(HudModule.class::cast)
                .toList();
    }

    public boolean isEnabled(String moduleId) {
        EasyModule module = modules.get(moduleId);
        return module != null && module.isEnabled();
    }

    public boolean setEnabled(String moduleId, boolean enabled) {
        EasyModule module = modules.get(moduleId);
        if (module == null) {
            return false;
        }

        module.setEnabled(enabled);
        return true;
    }

    public void setChangeListener(Runnable changeListener) {
        this.changeListener = changeListener == null ? () -> {
        } : changeListener;
    }

    private void notifyChanged() {
        try {
            changeListener.run();
        } catch (Throwable throwable) {
            LOGGER.error("Module change listener failed", throwable);
        }
    }

    private void dispatchClientTick(ClientTickEvent event) {
        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onClientTick(event));
            }
        }
    }

    private void dispatchHudRender(HudRenderEvent event) {
        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onHudRender(event));
            }
        }
    }

    private void dispatchKeyInput(KeyInputEvent event) {
        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onKeyInput(event));
            }
        }
    }

    private void dispatchMouseInput(MouseInputEvent event) {
        ClickTracker.record(event.button(), event.action());

        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onMouseInput(event));
            }
        }
    }

    private void dispatchMouseMove(MouseMoveEvent event) {
        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onMouseMove(event));
            }
        }
    }

    private void dispatchMouseScroll(MouseScrollEvent event) {
        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onMouseScroll(event));
            }
        }
    }

    private void dispatchChatReceive(ChatReceiveEvent event) {
        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onChatReceive(event));
            }
        }
    }

    private void dispatchAttackEntity(AttackEntityEvent event) {
        for (EasyModule module : modules()) {
            if (module.isEnabled()) {
                runSafely(module, () -> module.onAttackEntity(event));
            }
        }
    }

    private void runSafely(EasyModule module, Runnable action) {
        try {
            action.run();
        } catch (Throwable throwable) {
            LOGGER.error("Module {} failed while handling an event", module.id(), throwable);
        }
    }
}
