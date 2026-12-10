package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import io.cribest7890.easyclient.module.ClickTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class CpsCounterModule extends HudModule {
    private final BooleanSetting showLabels;
    private final BooleanSetting chroma;
    private final ColorSetting color;

    public CpsCounterModule() {
        super("cps", "CPS Counter", "Shows left and right clicks per second", 4, 176, 64, 12);
        this.showLabels = addSetting(new BooleanSetting("labels", "Show LMB/RMB labels", true));
        this.chroma = addSetting(new BooleanSetting("chroma", "Animate the CPS text with chroma colors", false));
        this.color = addSetting(new ColorSetting("color", "CPS text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        GuiGraphicsExtractor graphics = event.graphics();
        Font font = event.font();
        int left = ClickTracker.leftCps();
        int right = ClickTracker.rightCps();
        String text = showLabels.get()
                ? "CPS L " + left + "  R " + right
                : left + " / " + right;

        int color = chroma.get() ? HudColorUtil.chroma(0L) : this.color.get();
        setSize(font.width(text) + 4, font.lineHeight + 2);
        graphics.text(font, text, getX() + 2, getY() + 1, color);
    }
}
