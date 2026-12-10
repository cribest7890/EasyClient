package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import io.cribest7890.easyclient.module.ClickTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class KeystrokesModule extends HudModule {
    private final ColorSetting activeColor;
    private final ColorSetting inactiveColor;
    private final BooleanSetting chroma;
    private final BooleanSetting showCps;

    public KeystrokesModule() {
        super("keystrokes", "Keystrokes", "Shows WASD, mouse buttons, space, and real CPS", 4, 80, 74, 92);
        this.activeColor = addSetting(new ColorSetting("activeColor", "Color used while a key is held", 0xFF8B5CF6));
        this.inactiveColor = addSetting(new ColorSetting("inactiveColor", "Color used while a key is released", 0xFF232631));
        this.chroma = addSetting(new BooleanSetting("chroma", "Animate active keys with chroma colors", false));
        this.showCps = addSetting(new BooleanSetting("showCps", "Show real clicks per second on mouse keys", true));
    }

    @Override
    public void render(HudRenderEvent event) {
        Minecraft minecraft = event.client();
        if (minecraft.player == null || minecraft.options == null) {
            return;
        }

        GuiGraphicsExtractor graphics = event.graphics();
        Font font = event.font();
        int x = getX();
        int y = getY();
        setSize(74, 92);

        drawKey(graphics, font, x + 26, y, 22, 22, "W", minecraft.options.keyUp.isDown(), 0);
        drawKey(graphics, font, x + 2, y + 24, 22, 22, "A", minecraft.options.keyLeft.isDown(), 120);
        drawKey(graphics, font, x + 26, y + 24, 22, 22, "S", minecraft.options.keyDown.isDown(), 240);
        drawKey(graphics, font, x + 50, y + 24, 22, 22, "D", minecraft.options.keyRight.isDown(), 360);

        drawMouseKey(graphics, font, x + 2, y + 48, 34, 22, "LMB",
                minecraft.mouseHandler.isLeftPressed(), ClickTracker.leftCps(), 480);
        drawMouseKey(graphics, font, x + 38, y + 48, 34, 22, "RMB",
                minecraft.mouseHandler.isRightPressed(), ClickTracker.rightCps(), 600);

        drawKey(graphics, font, x + 2, y + 72, 70, 18, "SPACE",
                minecraft.options.keyJump.isDown(), 720);
    }

    private void drawKey(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height,
                         String label, boolean pressed, long chromaOffset) {
        drawBox(graphics, x, y, width, height, pressed, chromaOffset);
        int color = pressed ? 0xFFF8FAFC : 0xFF9BA0AE;
        graphics.text(font, label, x + (width - font.width(label)) / 2, y + (height - 8) / 2, color);
    }

    private void drawMouseKey(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height,
                              String label, boolean pressed, int cps, long chromaOffset) {
        drawBox(graphics, x, y, width, height, pressed, chromaOffset);
        int color = pressed ? 0xFFF8FAFC : 0xFF9BA0AE;
        graphics.text(font, label, x + (width - font.width(label)) / 2, y + 2, color);
        if (showCps.get()) {
            String value = Integer.toString(cps);
            graphics.text(font, value, x + (width - font.width(value)) / 2, y + 11,
                    pressed ? 0xFFFFFFFF : 0xFF6B7280);
        }
    }

    private void drawBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                         boolean pressed, long chromaOffset) {
        int fill;
        if (pressed) {
            fill = chroma.get() ? HudColorUtil.chroma(chromaOffset) : activeColor.get();
        } else {
            fill = inactiveColor.get();
        }
        graphics.fill(x, y, x + width, y + height, fill);
    }
}
