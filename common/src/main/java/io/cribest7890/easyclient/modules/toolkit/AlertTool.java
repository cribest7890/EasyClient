package io.cribest7890.easyclient.modules.toolkit;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import java.util.function.Predicate;

final class AlertTool extends EasyModule {
    private final Predicate<Minecraft> condition;
    private final String message;
    private LocalPlayer owner;
    private boolean active;

    AlertTool(String id, String name, String message, Predicate<Minecraft> condition) {
        super(id, name, "Local alert: " + message, ModuleCategory.ALERTS);
        this.condition = condition;
        this.message = message;
    }

    @Override public void onClientTick(ClientTickEvent event) {
        var mc = event.client();
        if (mc.player != owner) { owner = mc.player; active = false; }
        if (owner == null || mc.level == null || owner.tickCount % 10 != 0) return;
        boolean now = condition.test(mc);
        if (now && !active) ActionTool.say(mc, message);
        active = now;
    }
    @Override protected void onDisable() { owner = null; active = false; }
}
