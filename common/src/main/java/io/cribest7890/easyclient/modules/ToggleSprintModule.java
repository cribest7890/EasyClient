package io.cribest7890.easyclient.modules;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

public final class ToggleSprintModule extends HudModule {
    private final KeybindSetting toggleKey;
    private final BooleanSetting showStatus;
    private final BooleanSetting showWhenOff;
    private final ColorSetting onColor;
    private final ColorSetting offColor;

    private boolean toggled;

    public ToggleSprintModule() {
        super("togglesprint", "Toggle Sprint", "Keeps sprint enabled until toggled off", 4, 192, 84, 12);
        this.toggleKey = addSetting(new KeybindSetting("toggleKey", "Key used to toggle sprint", InputConstants.KEY_R));
        this.showStatus = addSetting(new BooleanSetting("showStatus", "Show the sprint state on the HUD", true));
        this.showWhenOff = addSetting(new BooleanSetting("showWhenOff", "Show the HUD while sprint is off", true));
        this.onColor = addSetting(new ColorSetting("onColor", "Text color while sprint is on", 0xFF4ADE80));
        this.offColor = addSetting(new ColorSetting("offColor", "Text color while sprint is off", 0xFF9BA0AE));
    }

    @Override
    public void onKeyInput(KeyInputEvent event) {
        if (event.isPressed() && event.key() == toggleKey.get()) {
            toggled = !toggled;
        }
    }

    @Override
    public void onClientTick(ClientTickEvent event) {
        if (!toggled) {
            return;
        }

        LocalPlayer player = event.client().player;
        if (player == null || player.input == null || player.isShiftKeyDown()) {
            return;
        }

        if (player.input.hasForwardImpulse()) {
            player.setSprinting(true);
        }
    }

    @Override
    public void render(HudRenderEvent event) {
        if (!showStatus.get() || (!toggled && !showWhenOff.get())) {
            setSize(1, 1);
            return;
        }

        GuiGraphicsExtractor graphics = event.graphics();
        Font font = event.font();
        String text = "Sprint: " + (toggled ? "ON" : "OFF");
        setSize(font.width(text) + 4, font.lineHeight + 2);
        graphics.text(font, text, getX() + 2, getY() + 1, toggled ? onColor.get() : offColor.get());
    }

    @Override
    protected void onDisable() {
        toggled = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.setSprinting(false);
        }
    }
}
