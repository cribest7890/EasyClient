package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collection;

public final class PotionHudModule extends HudModule {
    private final BooleanSetting showDuration;
    private final BooleanSetting showAmplifier;
    private final ColorSetting textColor;

    public PotionHudModule() {
        super("potionhud", "Potion HUD", "Shows active potion effects and their timers", 120, 100, 120, 40);
        this.showDuration = addSetting(new BooleanSetting("duration", "Show effect timers", true));
        this.showAmplifier = addSetting(new BooleanSetting("amplifier", "Show effect amplifier levels", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Effect text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        if (event.client().player == null) {
            return;
        }

        LivingEntity player = event.client().player;
        Collection<MobEffectInstance> effects = player.getActiveEffects();
        GuiGraphicsExtractor graphics = event.graphics();
        Font font = event.font();
        int x = getX();
        int y = getY();
        int row = 0;
        int width = 0;

        for (MobEffectInstance instance : effects) {
            MobEffect effect = instance.getEffect().value();
            String text = effect.getDisplayName().getString();
            if (showAmplifier.get() && instance.getAmplifier() > 0) {
                text += " " + (instance.getAmplifier() + 1);
            }
            if (showDuration.get()) {
                text += "  " + duration(instance);
            }

            int color = effect.getColor();
            int renderedColor = color == 0 ? textColor.get() : 0xFF000000 | color;
            graphics.text(font, text, x + 2, y + row * 12, renderedColor);
            width = Math.max(width, font.width(text) + 4);
            row++;
        }

        if (row == 0) {
            graphics.text(font, "No effects", x + 2, y + 2, 0xFF9BA0AE);
            width = font.width("No effects") + 4;
        }

        setSize(width, Math.max(12, row * 12));
    }

    private static String duration(MobEffectInstance instance) {
        if (instance.isInfiniteDuration()) {
            return "Infinite";
        }

        int totalSeconds = Math.max(0, instance.getDuration() / 20);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
}
