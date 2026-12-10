package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;

import java.util.Locale;

public final class DirectionModule extends HudModule {
    private final BooleanSetting showLabel;
    private final BooleanSetting showYaw;
    private final ColorSetting textColor;

    public DirectionModule() {
        super("direction", "Direction", "Displays the direction the player is facing", 4, 304, 100, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Direction label", true));
        this.showYaw = addSetting(new BooleanSetting("yaw", "Append the raw yaw", false));
        this.textColor = addSetting(new ColorSetting("textColor", "Direction text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        LocalPlayer player = event.client().player;
        if (player == null) {
            return;
        }

        float yaw = player.getYRot();
        String text = (showLabel.get() ? "Facing: " : "")
                + Direction.fromYRot(yaw).getName().toUpperCase(Locale.ROOT);
        if (showYaw.get()) {
            text += String.format(Locale.ROOT, " (%.0f)", yaw);
        }

        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, textColor.get());
    }
}
