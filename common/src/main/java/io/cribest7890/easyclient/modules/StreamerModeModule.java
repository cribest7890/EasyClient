package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import io.cribest7890.easyclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;

public final class StreamerModeModule extends EasyModule {
    private static final StreamerModeModule INSTANCE = new StreamerModeModule();
    private final KeybindSetting key = addSetting(new KeybindSetting("toggleKey", "Toggle Streamer Mode while playing", InputConstants.KEY_F10));

    private StreamerModeModule() {
        super("streamermode", "Streamer Mode", "Hide private HUD data, chat, the player list and player labels", ModuleCategory.CONTROLS);
    }

    public static void register(ModuleManager manager) {
        manager.register(INSTANCE);
        // Disabled modules don't receive normal module key dispatch. The switch must work both ways.
        EasyClientCore.eventBus().subscribe(KeyInputEvent.class, INSTANCE::handleToggle);
    }

    public static boolean active() {
        return INSTANCE.isEnabled();
    }

    private void handleToggle(KeyInputEvent event) {
        if (!event.isPressed() || key.get() < 0 || event.key() != key.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.screen() != null) return;
        toggle();
        event.cancel();
    }

    @Override public void onHudRender(HudRenderEvent event) {
        String label = "Streamer Mode";
        event.graphics().text(event.font(), label, event.width() - event.font().width(label) - 4, 4, 0xFFFFFFFF);
    }
}
