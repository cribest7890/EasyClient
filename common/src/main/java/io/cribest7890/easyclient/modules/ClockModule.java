package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class ClockModule extends HudModule {
    private static final DateTimeFormatter TWENTY_FOUR_HOUR = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
    private static final DateTimeFormatter TWELVE_HOUR = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);

    private final BooleanSetting showLabel;
    private final BooleanSetting twentyFourHour;
    private final ColorSetting textColor;

    public ClockModule() {
        super("clock", "Clock", "Displays the local system time", 4, 336, 66, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Clock label", true));
        this.twentyFourHour = addSetting(new BooleanSetting("24h", "Use 24-hour time", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Clock text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        String time = LocalTime.now().format(twentyFourHour.get() ? TWENTY_FOUR_HOUR : TWELVE_HOUR);
        String text = (showLabel.get() ? "Time: " : "") + time;

        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, textColor.get());
    }
}
