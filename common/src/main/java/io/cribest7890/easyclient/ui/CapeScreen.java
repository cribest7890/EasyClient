package io.cribest7890.easyclient.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.cape.CapeManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class CapeScreen extends Screen {
    private static final String[] BUTTONS = {"Equip", "Delete", "Refresh", "Import", "Back"};

    private List<CapeManager.CapeEntry> capes = List.of();
    private int selected = -1;
    private int scroll;
    private int tickCounter;
    private String status = "";
    private int statusColor = Ui.TEXT_DIM;
    private long statusUntil;

    private EditBox urlBox;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listX;
    private int listY;
    private int listWidth;
    private int listHeight;
    private int previewX;
    private int previewY;

    public CapeScreen() {
        super(Component.literal("Capes"));
    }

    @Override
    protected void init() {
        clearWidgets();

        panelWidth = Math.min(440, width - 24);
        panelHeight = Math.min(300, height - 24);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        listX = panelX + 12;
        listY = panelY + 62;
        listWidth = Math.min(190, (panelWidth - 40) / 2);
        listHeight = panelHeight - 116;
        previewX = listX + listWidth + 18;
        previewY = listY + 12;

        String draft = urlBox == null ? "" : urlBox.getValue();
        urlBox = new EditBox(font, previewX, panelY + panelHeight - 64, panelWidth - (previewX - panelX) - 16, 18,
                Component.literal("Cape URL"));
        urlBox.setHint(Component.literal("PNG path or URL"));
        urlBox.setMaxLength(2048);
        urlBox.setValue(draft);
        urlBox.setBordered(true);
        urlBox.setTextColor(Ui.TEXT);
        addRenderableWidget(urlBox);

        CapeManager.get().refresh();
        refresh();
    }

    private void refresh() {
        CapeManager.CapeEntry previous = selectedCape();
        capes = CapeManager.get().entries();
        String active = CapeManager.get().selectedName();
        selected = -1;
        if (previous != null) {
            for (int i = 0; i < capes.size(); i++) {
                if (capes.get(i).name().equals(previous.name())) { selected = i; break; }
            }
        }
        if (selected < 0 || selected >= capes.size()) {
            selected = -1;
            for (int index = 0; index < capes.size(); index++) {
                if (capes.get(index).name().equals(active)) {
                    selected = index;
                    break;
                }
            }
            if (selected < 0 && !capes.isEmpty()) {
                selected = 0;
            }
        }
        scroll = Ui.clamp(scroll, 0, Math.max(0, capes.size() - visibleRows()));
    }

    private int visibleRows() {
        return Math.max(1, listHeight / 21);
    }

    @Override
    public void tick() {
        super.tick();
        if (++tickCounter >= 20) {
            tickCounter = 0;
            refresh();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Ui.panel(graphics, panelX, panelY, panelWidth, panelHeight);
        graphics.fill(panelX + 10, panelY + 12, panelX + 13, panelY + 24, Ui.ACCENT);
        graphics.text(font, "Capes", panelX + 19, panelY + 13, Ui.TEXT);
        graphics.text(font, "Drop PNG to import. Double-click to equip.", panelX + 19,
                panelY + 27, Ui.TEXT_DIM);

        graphics.fill(listX, listY - 2, listX + listWidth, listY + listHeight + 2, Ui.PANEL_ALT);
        graphics.text(font, "Available capes", listX + 4, listY - 14, Ui.TEXT_DIM);

        if (capes.isEmpty()) {
            graphics.text(font, "No capes installed", listX + 8, listY + 8, Ui.TEXT_DIM);
        }

        int rows = visibleRows();
        for (int row = 0; row < rows; row++) {
            int index = row + scroll;
            if (index >= capes.size()) {
                break;
            }

            CapeManager.CapeEntry entry = capes.get(index);
            int rowY = listY + row * 21;
            boolean hovered = Ui.hover(mouseX, mouseY, listX + 2, rowY, listWidth - 4, 20);
            boolean isSelected = index == selected;
            if (isSelected || hovered) {
                graphics.fill(listX + 2, rowY, listX + listWidth - 2, rowY + 20,
                        isSelected ? Ui.ACCENT_DARK : Ui.PANEL_HOVER);
            }
            boolean equipped = entry.name().equals(CapeManager.get().selectedName());
            graphics.text(font, font.plainSubstrByWidth(entry.name(), listWidth - 44), listX + 8, rowY + 6, Ui.TEXT);
            if (equipped) graphics.text(font, "ON", listX + listWidth - 32, rowY + 6, Ui.SUCCESS);
            if (entry.error() != null && !entry.error().isBlank()) {
                graphics.text(font, "!", listX + listWidth - 16, rowY + 6, Ui.DANGER);
            }
        }

        if (capes.size() > rows) {
            int barX = listX + listWidth + 5;
            graphics.fill(barX, listY, barX + 3, listY + listHeight, Ui.PANEL_ALT);
            int thumbHeight = Math.max(16, listHeight * rows / capes.size());
            int thumbY = listY + (listHeight - thumbHeight) * scroll / Math.max(1, capes.size() - rows);
            graphics.fill(barX, thumbY, barX + 3, thumbY + thumbHeight, Ui.ACCENT);
        }

        drawPreview(graphics);

        for (int index = 0; index < BUTTONS.length; index++) {
            Ui.button(graphics, font, buttonX(index), buttonY(), buttonWidth(), 20, BUTTONS[index],
                    overButton(index, mouseX, mouseY), index == 0);
        }

        if (System.currentTimeMillis() < statusUntil && !status.isEmpty()) {
            graphics.text(font, font.plainSubstrByWidth(status, panelWidth - 24), panelX + 12, panelY + panelHeight - 14, statusColor);
        } else if (!CapeManager.get().status().isBlank()) {
            graphics.text(font, font.plainSubstrByWidth(CapeManager.get().status(), panelWidth - 24), panelX + 12, panelY + panelHeight - 14, Ui.TEXT_DIM);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawPreview(GuiGraphicsExtractor graphics) {
        int room = panelX + panelWidth - 16 - previewX;
        int height = Math.min(80, Math.min(room / 2, urlBox.getY() - previewY - 18));
        if (height < 8) return;
        int width = Math.max(1, height * 10 / 16);
        int x = previewX + (room - width) / 2;
        int y = previewY;
        graphics.fill(x - 2, y - 2, x + width + 2, y + height + 2, Ui.PANEL_ALT);

        CapeManager.CapeEntry entry = selectedCape();
        if (entry == null) {
            graphics.text(font, "Select a cape", x + 8, y + 8, Ui.TEXT_DIM);
            return;
        }

        CapeManager.get().ensureTexture(entry);
        Identifier texture = entry.texture();
        if (texture == null) {
            String label = entry.error().isBlank() ? "Loading cape..." : entry.error();
            graphics.text(font, label, x + 8, y + 8, entry.error().isBlank() ? Ui.TEXT_DIM : Ui.DANGER);
            return;
        }

        // The API takes opposite screen corners and paired U bounds, then paired V bounds.
        graphics.blit(texture, x, y, x + width, y + height, 1f / 64f, 11f / 64f, 1f / 32f, 17f / 32f);
        graphics.text(font, font.plainSubstrByWidth(entry.name(), room), previewX, y + height + 5, Ui.TEXT);
    }

    private CapeManager.CapeEntry selectedCape() {
        return selected >= 0 && selected < capes.size() ? capes.get(selected) : null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }

        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        double mouseX = event.x();
        double mouseY = event.y();

        if (mouseY >= listY && mouseY < listY + listHeight && mouseX >= listX && mouseX < listX + listWidth) {
            int row = (int) ((mouseY - listY) / 21);
            int index = row + scroll;
            if (row < visibleRows() && index >= 0 && index < capes.size()) {
                selected = index;
                if (doubleClick) handleButton(0);
                return true;
            }
        }

        for (int index = 0; index < BUTTONS.length; index++) {
            if (overButton(index, mouseX, mouseY)) {
                handleButton(index);
                return true;
            }
        }

        return false;
    }

    private int buttonWidth() { return (panelWidth - 24 - 4 * (BUTTONS.length - 1)) / BUTTONS.length; }
    private int buttonX(int index) { return panelX + 12 + index * (buttonWidth() + 4); }
    private int buttonY() { return panelY + panelHeight - 40; }
    private boolean overButton(int index, double x, double y) {
        return Ui.hover(x, y, buttonX(index), buttonY(), buttonWidth(), 20);
    }

    private void handleButton(int index) {
        CapeManager manager = CapeManager.get();
        CapeManager.CapeEntry entry = selectedCape();

        switch (index) {
            case 0 -> {
                if (entry == null) {
                    setStatus("Select a cape first", Ui.WARN);
                } else {
                    manager.select(entry.name());
                    setStatus("Selected " + entry.name(), Ui.SUCCESS);
                }
            }
            case 1 -> {
                if (entry == null) {
                    setStatus("Select a cape first", Ui.WARN);
                } else {
                    manager.delete(entry.name());
                    selected = -1;
                    refresh();
                    setStatus("Deleted " + entry.name(), Ui.SUCCESS);
                }
            }
            case 2 -> {
                manager.refresh();
                refresh();
                setStatus("Refreshed cape list", Ui.SUCCESS);
            }
            case 3 -> {
                String url = urlBox.getValue().trim();
                if (url.startsWith("https://") || url.startsWith("http://")) manager.addFromUrl(url);
                else {
                    if (url.isBlank()) { setStatus("Drop a PNG or paste its file path", Ui.WARN); return; }
                    try { manager.importFile(java.nio.file.Path.of(url)); }
                    catch (java.nio.file.InvalidPathException ex) { setStatus("Invalid file path", Ui.WARN); return; }
                }
                urlBox.setValue("");
                setStatus(manager.status(), Ui.TEXT_DIM);
            }
            case 4 -> {
                EasyClientCore.saveConfig();
                minecraft.gui.setScreen(new ClickGuiScreen());
            }
            default -> {
            }
        }
    }

    @Override public void onFilesDrop(List<java.nio.file.Path> files) {
        for (var file : files) CapeManager.get().importFile(file);
        statusUntil = 0;
    }

    private void setStatus(String message, int color) {
        status = message;
        statusColor = color;
        statusUntil = System.currentTimeMillis() + 4000L;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (Ui.hover(mouseX, mouseY, listX, listY, listWidth, listHeight) && capes.size() > visibleRows()) {
            scroll = Ui.clamp(scroll - (int) Math.round(verticalAmount), 0, capes.size() - visibleRows());
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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
