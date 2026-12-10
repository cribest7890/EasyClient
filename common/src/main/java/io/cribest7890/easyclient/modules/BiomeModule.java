package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.player.LocalPlayer;

import java.util.Locale;

public final class BiomeModule extends HudModule {
    private final BooleanSetting showLabel;
    private final ColorSetting textColor;

    public BiomeModule() {
        super("biome", "Biome", "Displays the biome at the player's position", 4, 384, 100, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Biome label", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Biome text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        LocalPlayer player = event.client().player;
        if (player == null) {
            return;
        }

        String biome = player.level().getBiome(player.blockPosition()).getRegisteredName();
        int namespace = biome.indexOf(':');
        if (namespace >= 0) {
            biome = biome.substring(namespace + 1);
        }
        biome = biome.replace('_', ' ');
        if (!biome.isEmpty()) {
            biome = Character.toUpperCase(biome.charAt(0)) + biome.substring(1);
        }

        String text = (showLabel.get() ? "Biome: " : "") + biome;
        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, textColor.get());
    }
}
