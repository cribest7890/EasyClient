package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;

public final class ServerIpModule extends HudModule {
    private final BooleanSetting showLabel;
    private final BooleanSetting showSingleplayer;
    private final ColorSetting textColor;

    public ServerIpModule() {
        super("serverip", "Server IP", "Displays the address of the connected server", 4, 224, 120, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Server label", true));
        this.showSingleplayer = addSetting(new BooleanSetting("singleplayer", "Show Singleplayer when no server is connected", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Server IP text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        if (StreamerModeModule.active()) return;
        Minecraft minecraft = event.client();
        ServerData server = minecraft.getCurrentServer();
        String address;
        if (server != null && server.ip != null && !server.ip.isBlank()) {
            address = server.ip;
        } else if (minecraft.getSingleplayerServer() != null) {
            if (!showSingleplayer.get()) {
                setSize(1, 1);
                return;
            }
            address = "Singleplayer";
        } else {
            setSize(1, 1);
            return;
        }

        String text = (showLabel.get() ? "Server: " : "") + address;
        GuiGraphicsExtractor graphics = event.graphics();
        Font font = event.font();
        setSize(font.width(text) + 4, font.lineHeight + 2);
        graphics.text(font, text, getX() + 2, getY() + 1, textColor.get());
    }
}
