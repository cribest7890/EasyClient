package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;

public final class FrameTimeGraphModule extends HudModule {
    private static final long SPIKE_NS = 33_333_333L;
    private static final long FULL_HEIGHT_NS = 50_000_000L;
    private static final int PAD = 2;

    private final FrameTimeHistory history = new FrameTimeHistory();
    private final BooleanSetting background = addSetting(new BooleanSetting("background", "Draw a dark graph background", true));
    private final ColorSetting barColor = addSetting(new ColorSetting("barColor", "Normal frame color", 0xFF62C6B3));
    private final ColorSetting spikeColor = addSetting(new ColorSetting("spikeColor", "Slow frame color", 0xFFFF765F));
    private long labelTenths = -1;
    private String label = "-- ms";

    public FrameTimeGraphModule() {
        super("frametimegraph", "Frame-Time Graph", "Shows recent frame durations in milliseconds", 4, 100, FrameTimeHistory.CAPACITY + 2 * PAD, 42);
    }

    @Override
    protected void onDisable() {
        history.clear();
        labelTenths = -1;
        label = "-- ms";
    }

    @Override
    public void render(HudRenderEvent event) {
        // The last measured client frame, independent of tick speed and HUD visibility gaps.
        history.add(event.client().getFrameTimeNs());
        int x = getX(), y = getY(), width = getWidth(), height = getHeight();
        var graphics = event.graphics();
        if (background.get()) graphics.fill(x, y, x + width, y + height, 0xAA151820);

        if (history.size() > 0) {
            long tenths = Math.round(history.atAge(0) / 100_000.0);
            if (tenths != labelTenths) {
                labelTenths = tenths;
                label = (tenths / 10) + "." + (tenths % 10) + " ms";
            }
        }
        int plotWidth = width - 2 * PAD;
        int header = event.font().lineHeight + PAD;
        if (height >= header + PAD && event.font().width(label) <= plotWidth) {
            graphics.text(event.font(), label, x + PAD, y + PAD, 0xFFF2F3F7);
        } else {
            header = 0;
        }
        int plotHeight = height - 2 * PAD - header;
        if (plotWidth <= 0 || plotHeight <= 0) return;

        int bottom = y + height - PAD;
        int right = x + width - PAD;
        int slots = Math.min(plotWidth, FrameTimeHistory.CAPACITY);
        int count = Math.min(slots, history.size());
        int normal = barColor.get(), spike = spikeColor.get();
        for (int age = 0; age < count; age++) {
            long ns = history.atAge(age);
            int barHeight = Math.max(1, (int) (Math.min(ns, FULL_HEIGHT_NS) * (long) plotHeight / FULL_HEIGHT_NS));
            int left = right - (int) ((long) (age + 1) * plotWidth / slots);
            int end = right - (int) ((long) age * plotWidth / slots);
            graphics.fill(left, bottom - barHeight, end, bottom, ns >= SPIKE_NS ? spike : normal);
        }
    }
}
