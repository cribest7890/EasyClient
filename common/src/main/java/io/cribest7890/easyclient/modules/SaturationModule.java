package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.food.FoodData;

import java.util.Locale;

public final class SaturationModule extends HudModule {
    private final BooleanSetting showLabel;
    private final BooleanSetting showFood;
    private final ColorSetting textColor;

    public SaturationModule() {
        super("saturation", "Saturation", "Displays saturation and food level", 4, 352, 100, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Saturation label", true));
        this.showFood = addSetting(new BooleanSetting("food", "Append the food level", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Saturation text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        LocalPlayer player = event.client().player;
        if (player == null) {
            return;
        }

        FoodData food = player.getFoodData();
        String text = (showLabel.get() ? "Sat: " : "")
                + String.format(Locale.ROOT, "%.1f", food.getSaturationLevel());
        if (showFood.get()) {
            text += " | Food: " + food.getFoodLevel();
        }

        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, textColor.get());
    }
}
