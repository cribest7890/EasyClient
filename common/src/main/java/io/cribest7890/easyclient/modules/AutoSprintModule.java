package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import net.minecraft.client.Minecraft;

public final class AutoSprintModule extends EasyModule {
    public AutoSprintModule() {
        super("autosprint", "Auto Sprint", "Automatically sprints while moving forward", ModuleCategory.UTILITY);
    }

    @Override
    public void onClientTick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        if (minecraft.player != null && minecraft.player.input != null && minecraft.player.input.hasForwardImpulse()) {
            minecraft.player.setSprinting(true);
        }
    }
}
