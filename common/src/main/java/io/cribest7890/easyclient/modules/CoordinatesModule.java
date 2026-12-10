package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.Locale;

public final class CoordinatesModule extends HudModule {
    private final BooleanSetting showDimension;

    public CoordinatesModule() {
        super("coords", "Coordinates", "Displays the player's current position", 4, 20, 100, 12);
        this.showDimension = addSetting(new BooleanSetting("dimension", "Append the current dimension", false));
    }

    @Override
    public void render(HudRenderEvent event) {
        if (StreamerModeModule.active()) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        String text = String.format(Locale.ROOT, "XYZ: %.1f, %.1f, %.1f", player.getX(), player.getY(), player.getZ());
        if (showDimension.get()) {
            text += " [" + player.level().dimension().identifier() + "]";
        }

        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, 0xFFFFFFFF);
    }
}
