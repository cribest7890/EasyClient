package io.cribest7890.easyclient.modules.toolkit;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;

class ActionTool extends EasyModule {
    private final KeybindSetting trigger = addSetting(new KeybindSetting("actionKey", "Assign a key to use this tool", -1));
    private final Consumer<Minecraft> action;

    ActionTool(String id, String name, String description, ModuleCategory group, Consumer<Minecraft> action) {
        super(id, name, description, group);
        this.action = action;
    }

    @Override public final void onKeyInput(KeyInputEvent event) {
        if (!event.isPressed() || trigger.get() < 0 || event.key() != trigger.get()) return;
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && mc.gui.screen() == null) action.accept(mc);
    }

    static void say(Minecraft mc, String text) { mc.gui.hud.getChat().addClientSystemMessage(Component.literal(text)); }
    static void copy(Minecraft mc, String text) { mc.keyboardHandler.setClipboard(text); say(mc, "Copied: " + text); }
}
