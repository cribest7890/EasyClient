package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public final class SpeedModule extends HudModule {
    private final BooleanSetting showLabel;
    private final ColorSetting textColor;

    public SpeedModule() {
        super("speed", "Speed", "Displays horizontal movement speed in blocks per second", 4, 320, 86, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Speed label", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Speed text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        LocalPlayer player = event.client().player;
        if (player == null) {
            return;
        }

        Vec3 movement = player.getDeltaMovement();
        double blocksPerSecond = Math.sqrt(movement.x * movement.x + movement.z * movement.z) * 20.0D;
        String text = (showLabel.get() ? "Speed: " : "")
                + String.format(Locale.ROOT, "%.2f b/s", blocksPerSecond);

        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, textColor.get());
    }
}
