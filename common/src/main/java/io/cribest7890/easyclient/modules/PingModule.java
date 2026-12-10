package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PingModule extends HudModule {
    private final BooleanSetting showLabel;
    private final ColorSetting textColor;

    public PingModule() {
        super("ping", "Ping", "Displays your current server latency", 4, 208, 70, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Ping label", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Ping text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        Minecraft minecraft = event.client();
        if (minecraft.player == null) {
            return;
        }

        ClientPacketListener connection = minecraft.getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(minecraft.player.getUUID());
        int latency = info == null ? 0 : info.getLatency();
        String text = (showLabel.get() ? "Ping: " : "") + latency + " ms";

        GuiGraphicsExtractor graphics = event.graphics();
        Font font = event.font();
        setSize(font.width(text) + 4, font.lineHeight + 2);
        graphics.text(font, text, getX() + 2, getY() + 1, textColor.get());
    }
}
