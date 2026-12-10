package io.cribest7890.easyclient.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Ui {
    public static int BG, PANEL, PANEL_ALT, PANEL_HOVER, BORDER, ACCENT, ACCENT_DARK, TEXT, TEXT_DIM;
    static { resetPalette(); }

    public static void resetPalette() {
        BG = 0xE6101118;
        PANEL = 0xF01A1C24;
        PANEL_ALT = 0xFF232631;
        PANEL_HOVER = 0xFF2B2F3D;
        BORDER = 0xFF343846;
        ACCENT = 0xFF8B5CF6;
        ACCENT_DARK = 0xFF6D3FD6;
        TEXT = 0xFFF2F3F7;
        TEXT_DIM = 0xFF9BA0AE;
    }

    public static void applyPalette(int accent, int panel, int text) {
        PANEL = panel;
        ACCENT = accent;
        TEXT = withAlpha(text, 255);
        int base = withAlpha(panel, 255);
        BG = withAlpha(lerpColor(base, 0xFF000000, 0.4F), 230);
        PANEL_ALT = lerpColor(base, TEXT, 0.06F);
        PANEL_HOVER = lerpColor(base, TEXT, 0.12F);
        BORDER = lerpColor(base, TEXT, 0.23F);
        ACCENT_DARK = lerpColor(accent, withAlpha(0, accent >>> 24), 0.23F);
        TEXT_DIM = lerpColor(base, TEXT, 0.68F);
    }
    public static final int SUCCESS = 0xFF4ADE80;
    public static final int DANGER = 0xFFF87171;
    public static final int WARN = 0xFFFBBF24;
    public static final int SHADOW = 0x66000000;

    private Ui() {
    }

    public static boolean hover(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    public static int lerpColor(int first, int second, float delta) {
        float amount = Math.max(0.0F, Math.min(1.0F, delta));
        int a = lerp((first >>> 24) & 0xFF, (second >>> 24) & 0xFF, amount);
        int r = lerp((first >>> 16) & 0xFF, (second >>> 16) & 0xFF, amount);
        int g = lerp((first >>> 8) & 0xFF, (second >>> 8) & 0xFF, amount);
        int b = lerp(first & 0xFF, second & 0xFF, amount);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int lerp(int first, int second, float amount) {
        return Math.round(first + (second - first) * amount);
    }

    public static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x + 2, y + 3, x + width + 2, y + height + 3, SHADOW);
        graphics.fill(x, y, x + width, y + height, PANEL);
    }

    public static void button(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height,
                              String label, boolean hovered, boolean active) {
        int fill = active ? ACCENT : hovered ? PANEL_HOVER : PANEL_ALT;
        graphics.fill(x, y, x + width, y + height, fill);
        int textColor = active || hovered ? TEXT : TEXT_DIM;
        graphics.text(font, label, x + (width - font.width(label)) / 2, y + (height - 8) / 2, textColor);
    }

    public static void toggle(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean enabled, float progress) {
        graphics.fill(x, y, x + width, y + height, enabled ? ACCENT : PANEL_ALT);
        int knobSize = height - 4;
        int knobX = x + 2 + Math.round((width - knobSize - 4) * Math.max(0.0F, Math.min(1.0F, progress)));
        graphics.fill(knobX, y + 2, knobX + knobSize, y + 2 + knobSize, enabled ? TEXT : TEXT_DIM);
    }

    public static void shadowText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color) {
        graphics.text(font, text, x + 1, y + 1, 0x80000000);
        graphics.text(font, text, x, y, color);
    }
}
