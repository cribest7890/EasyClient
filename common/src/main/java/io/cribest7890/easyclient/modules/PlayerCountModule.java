package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class PlayerCountModule extends HudModule {
    private final BooleanSetting showLabel;
    private final ColorSetting textColor;

    public PlayerCountModule() {
        super("playercount", "Player Count", "Displays the number of players on the server", 4, 400, 90, 12);
        this.showLabel = addSetting(new BooleanSetting("label", "Show the Player Count label", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Player Count text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        ClientPacketListener connection = event.client().getConnection();
        if (connection == null) {
            return;
        }

        int count = connection.getOnlinePlayers().size();
        String text = (showLabel.get() ? "Players: " : "") + count;

        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, textColor.get());
    }
}
