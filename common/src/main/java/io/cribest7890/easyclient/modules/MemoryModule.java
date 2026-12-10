package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;

public final class MemoryModule extends HudModule {
    private static final long BYTES_PER_MEGABYTE = 1_048_576L;

    private final BooleanSetting showLabel;
    private final ColorSetting textColor;

    public MemoryModule() {
        super("memory", "Memory", "Displays used and maximum JVM heap memory", 128, 120, 100, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Memory label", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Memory text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        Runtime runtime = Runtime.getRuntime();
        long used = (runtime.totalMemory() - runtime.freeMemory()) / BYTES_PER_MEGABYTE;
        long max = runtime.maxMemory() / BYTES_PER_MEGABYTE;
        String text = (showLabel.get() ? "Mem: " : "") + used + " / " + max + " MB";

        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        clampToScreen(event.width(), event.height());
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, textColor.get());
    }
}
