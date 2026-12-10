package io.cribest7890.easyclient.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.api.HudModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class HudEditorScreen extends Screen {
    private static final int GRID = 16;
    private boolean snapping = true;
    private HudModule draggingHud;
    private int guideX = -1;
    private int guideY = -1;

    public HudEditorScreen() {
        super(Component.literal("HUD Editor"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (snapping) drawGrid(graphics);
        List<HudModule> hudModules = hudModules();

        if (hudModules.isEmpty()) {
            graphics.text(font, "No HUD modules are enabled.", width / 2 - 62, height / 2 - 4, Ui.TEXT_DIM);
        }

        for (HudModule hud : hudModules) {
            boolean hovered = hud.bounds().contains(mouseX, mouseY);
            int x = hud.getX();
            int y = hud.getY();
            int w = hud.getWidth();
            int h = hud.getHeight();

            graphics.fill(x, y, x + w, y + h, hovered ? 0x552B2F3D : 0x331A1C24);
            graphics.text(font, hud.name(), x + 3, y + 3, Ui.TEXT);
            if (h >= 25 && (hovered || hud == draggingHud)) {
                graphics.text(font, w + "x" + h, x + 3, y + h - 11, Ui.TEXT_DIM);
            }
        }

        if (guideX >= 0) {
            graphics.fill(guideX, 0, guideX + 1, height, Ui.ACCENT);
        }
        if (guideY >= 0) {
            graphics.fill(0, guideY, width, guideY + 1, Ui.ACCENT);
        }

        graphics.text(font, "HUD Editor", 12, 12, Ui.TEXT);
        graphics.text(font, "Drag to move. Scroll to resize.",
                12, 24, Ui.TEXT_DIM);

        Ui.button(graphics, font, width - 150, 8, 68, 20, snapping ? "Snap: on" : "Snap: off",
                Ui.hover(mouseX, mouseY, width - 150, 8, 68, 20), snapping);
        boolean doneHovered = Ui.hover(mouseX, mouseY, width - 78, 8, 66, 20);
        Ui.button(graphics, font, width - 78, 8, 66, 20, "Done", doneHovered, true);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawGrid(GuiGraphicsExtractor graphics) {
        for (int x = 0; x < width; x += GRID) {
            graphics.fill(x, 0, x + 1, height, 0x0FFFFFFF);
        }
        for (int y = 0; y < height; y += GRID) {
            graphics.fill(0, y, width, y + 1, 0x0FFFFFFF);
        }
    }

    private List<HudModule> hudModules() {
        if (EasyClientCore.moduleManager() == null) {
            return List.of();
        }

        return EasyClientCore.moduleManager().hudModules().stream()
                .filter(HudModule::isEnabled)
                .toList();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }

        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        if (Ui.hover(event.x(), event.y(), width - 150, 8, 68, 20)) {
            snapping = !snapping;
            guideX = guideY = -1;
            return true;
        }
        if (Ui.hover(event.x(), event.y(), width - 78, 8, 66, 20)) {
            closeToClickGui();
            return true;
        }

        List<HudModule> hudModules = hudModules();
        for (int index = hudModules.size() - 1; index >= 0; index--) {
            HudModule hud = hudModules.get(index);
            if (hud.mousePressed(event.x(), event.y(), event.button())) {
                draggingHud = hud;
                guideX = -1;
                guideY = -1;
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingHud != null) {
            draggingHud.mouseDragged(event.x(), event.y());
            if (snapping) snap(draggingHud);
            else draggingHud.clampToScreen(width, height);
            return true;
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingHud != null) {
            draggingHud.mouseReleased();
            draggingHud = null;
            guideX = -1;
            guideY = -1;
            return true;
        }

        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        List<HudModule> modules = hudModules();
        for (int index = modules.size() - 1; index >= 0; index--) {
            HudModule hud = modules.get(index);
            if (!hud.bounds().contains(mouseX, mouseY)) {
                continue;
            }

            int delta = (int) Math.round(verticalAmount * 4.0D);
            hud.setSize(hud.getWidth() + delta, hud.getHeight() + delta);
            hud.clampToScreen(width, height);
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void snap(HudModule hud) {
        guideX = -1;
        guideY = -1;

        int centerX = (width - hud.getWidth()) / 2;
        int centerY = (height - hud.getHeight()) / 2;

        if (Math.abs(hud.getX() - centerX) <= 6) {
            hud.setPosition(centerX, hud.getY());
            guideX = width / 2;
        } else {
            int gridX = Math.round(hud.getX() / (float) GRID) * GRID;
            if (Math.abs(hud.getX() - gridX) <= 3) {
                hud.setPosition(gridX, hud.getY());
            }
        }

        if (Math.abs(hud.getY() - centerY) <= 6) {
            hud.setPosition(hud.getX(), centerY);
            guideY = height / 2;
        } else {
            int gridY = Math.round(hud.getY() / (float) GRID) * GRID;
            if (Math.abs(hud.getY() - gridY) <= 3) {
                hud.setPosition(hud.getX(), gridY);
            }
        }

        hud.clampToScreen(width, height);
    }

    private void closeToClickGui() {
        EasyClientCore.saveConfig();
        minecraft.gui.setScreen(new ClickGuiScreen());
    }

    @Override
    public void onClose() {
        EasyClientCore.saveConfig();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
