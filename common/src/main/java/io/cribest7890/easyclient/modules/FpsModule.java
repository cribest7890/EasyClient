package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import net.minecraft.client.Minecraft;

public final class FpsModule extends HudModule {
    private final BooleanSetting showLabel;

    public FpsModule() {
        super("fps", "FPS", "Displays the current frame rate", 4, 4, 60, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the FPS label", true));
    }

    @Override
    public void render(HudRenderEvent event) {
        String text = (showLabel.get() ? "FPS: " : "") + Minecraft.getInstance().getFps();
        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, 0xFFFFFFFF);
    }
}
