package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ChatReceiveEvent;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.NumberSetting;
import io.cribest7890.easyclient.api.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

import java.util.Locale;

public final class AutoGGModule extends EasyModule {
    private final StringSetting triggers;
    private final StringSetting ggText;
    private final NumberSetting delaySeconds;
    private final BooleanSetting caseSensitive;

    private long sendAt;
    private long lastSentAt;

    public AutoGGModule() {
        super("autogg", "AutoGG", "Sends a configurable message after a match ends", ModuleCategory.PVP);
        this.triggers = addSetting(new StringSetting(
                "triggers",
                "Comma-separated chat phrases that trigger the message",
                "1st Killer,2nd Killer,3rd Killer,You died,Winner,Game Over",
                512
        ));
        this.ggText = addSetting(new StringSetting("message", "Message sent after a trigger", "gg", 128));
        this.delaySeconds = addSetting(new NumberSetting("delay", "Delay before sending the message", 1.0D, 0.0D, 5.0D, 0.1D));
        this.caseSensitive = addSetting(new BooleanSetting("caseSensitive", "Match trigger phrases case-sensitively", false));
    }

    @Override
    public void onChatReceive(ChatReceiveEvent event) {
        if (sendAt > 0L) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastSentAt < 3000L) {
            return;
        }

        String message = event.message().getString();
        String haystack = caseSensitive.get() ? message : message.toLowerCase(Locale.ROOT);
        for (String trigger : triggers.get().split(",")) {
            String needle = trigger.trim();
            if (needle.isEmpty()) {
                continue;
            }
            if (!caseSensitive.get()) {
                needle = needle.toLowerCase(Locale.ROOT);
            }
            if (haystack.contains(needle)) {
                sendAt = now + Math.round(delaySeconds.get() * 1000.0D);
                return;
            }
        }
    }

    @Override
    public void onClientTick(ClientTickEvent event) {
        if (sendAt <= 0L || System.currentTimeMillis() < sendAt) {
            return;
        }

        sendAt = 0L;
        Minecraft minecraft = event.client();
        if (minecraft.player == null) {
            return;
        }

        ClientPacketListener connection = minecraft.getConnection();
        if (connection == null) {
            return;
        }

        String message = ggText.get().trim();
        if (message.isEmpty()) {
            return;
        }

        connection.sendChat(message);
        lastSentAt = System.currentTimeMillis();
    }

    @Override
    protected void onDisable() {
        sendAt = 0L;
    }
}
