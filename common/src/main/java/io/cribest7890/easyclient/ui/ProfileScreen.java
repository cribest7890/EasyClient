package io.cribest7890.easyclient.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.config.ProfileManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class ProfileScreen extends Screen {
    private static final String[] BUTTONS = {
            "Create", "Duplicate", "Delete", "Switch", "Copy JSON", "Paste JSON", "Back"
    };

    private EditBox nameBox;
    private List<String> profiles = List.of();
    private int selected = -1;
    private int scroll;
    private String status = "";
    private int statusColor = Ui.TEXT_DIM;
    private long statusUntil;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listX;
    private int listY;
    private int listWidth;
    private int listHeight;

    public ProfileScreen() {
        super(Component.literal("Profiles"));
    }

    @Override
    protected void init() {
        clearWidgets();

        panelWidth = Math.min(450, width - 24);
        panelHeight = Math.min(286, height - 24);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        listX = panelX + 12;
        listY = panelY + 64;
        listWidth = 190;
        listHeight = panelHeight - 94;

        nameBox = new EditBox(font, listX, panelY + 40, listWidth, 18, Component.literal("Profile name"));
        nameBox.setHint(Component.literal("New profile name"));
        nameBox.setBordered(false);
        nameBox.setTextColor(Ui.TEXT);
        addRenderableWidget(nameBox);

        refresh();
    }

    private ProfileManager profiles() {
        return EasyClientCore.profileManager();
    }

    private void refresh() {
        ProfileManager manager = profiles();
        profiles = manager == null ? List.of() : manager.listProfiles();
        if (selected < 0 && !profiles.isEmpty()) {
            selected = Math.max(0, profiles.indexOf(manager == null ? "" : manager.activeProfile()));
        }
        if (selected >= profiles.size()) {
            selected = profiles.size() - 1;
        }
        if (selected < 0) {
            selected = 0;
        }
        scroll = Ui.clamp(scroll, 0, Math.max(0, profiles.size() - visibleRows()));
    }

    private int visibleRows() {
        return Math.max(1, listHeight / 21);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Ui.panel(graphics, panelX, panelY, panelWidth, panelHeight);
        graphics.fill(panelX + 10, panelY + 12, panelX + 13, panelY + 24, Ui.ACCENT);
        graphics.text(font, "Profiles", panelX + 19, panelY + 13, Ui.TEXT);

        ProfileManager manager = profiles();
        String active = manager == null ? "none" : manager.activeProfile();
        graphics.text(font, "Active: " + active, panelX + 19 + font.width("Profiles") + 12, panelY + 14, Ui.TEXT_DIM);

        graphics.fill(listX, listY - 2, listX + listWidth, listY + listHeight + 2, Ui.PANEL_ALT);
        graphics.text(font, "Profiles", listX + 4, listY - 14, Ui.TEXT_DIM);

        int rows = visibleRows();
        for (int row = 0; row < rows; row++) {
            int index = row + scroll;
            if (index >= profiles.size()) {
                break;
            }

            String profile = profiles.get(index);
            int rowY = listY + row * 21;
            boolean hovered = Ui.hover(mouseX, mouseY, listX + 2, rowY, listWidth - 4, 20);
            boolean isSelected = index == selected;
            boolean isActive = profile.equals(active);

            if (isSelected || hovered) {
                graphics.fill(listX + 2, rowY, listX + listWidth - 2, rowY + 20,
                        isSelected ? Ui.ACCENT_DARK : Ui.PANEL_HOVER);
            }
            graphics.text(font, profile, listX + 8, rowY + 6, isActive ? Ui.SUCCESS : Ui.TEXT);
            if (isActive) {
                graphics.text(font, "active", listX + listWidth - 42, rowY + 6, Ui.SUCCESS);
            }
        }

        if (profiles.size() > rows) {
            int barX = listX + listWidth + 5;
            graphics.fill(barX, listY, barX + 3, listY + listHeight, Ui.PANEL_ALT);
            int thumbHeight = Math.max(16, listHeight * rows / profiles.size());
            int thumbY = listY + (listHeight - thumbHeight) * scroll / Math.max(1, profiles.size() - rows);
            graphics.fill(barX, thumbY, barX + 3, thumbY + thumbHeight, Ui.ACCENT);
        }

        int buttonX = panelX + panelWidth - 212;
        int buttonY = panelY + 40;
        for (int index = 0; index < BUTTONS.length; index++) {
            boolean hovered = Ui.hover(mouseX, mouseY, buttonX, buttonY, 200, 20);
            boolean backButton = index == 6;
            Ui.button(graphics, font, buttonX, buttonY, 200, 20, BUTTONS[index], hovered, backButton);
            buttonY += 25;
        }

        if (System.currentTimeMillis() < statusUntil && !status.isEmpty()) {
            graphics.text(font, status, panelX + 12, panelY + panelHeight - 16, statusColor);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
            if (index >= 0 && index < profiles.size()) {
                selected = index;
                return true;
            }
        }

        int buttonX = panelX + panelWidth - 212;
        int buttonY = panelY + 40;
        for (int index = 0; index < BUTTONS.length; index++) {
            if (Ui.hover(mouseX, mouseY, buttonX, buttonY, 200, 20)) {
                handleButton(index);
                return true;
            }
            buttonY += 25;
        }

        return false;
    }

    private void handleButton(int index) {
        ProfileManager manager = profiles();
        if (manager == null) {
            setStatus("Profile manager is not available", Ui.DANGER);
            return;
        }

        try {
            switch (index) {
                case 0 -> create(manager);
                case 1 -> duplicate(manager);
                case 2 -> delete(manager);
                case 3 -> switchProfile(manager);
                case 4 -> copy(manager);
                case 5 -> paste(manager);
                case 6 -> {
                    EasyClientCore.saveConfig();
                    minecraft.gui.setScreen(new ClickGuiScreen());
                }
                default -> {
                }
            }
        } catch (Throwable throwable) {
            setStatus(throwable.getMessage() == null ? throwable.getClass().getSimpleName() : throwable.getMessage(), Ui.DANGER);
        }
    }

    private void create(ProfileManager manager) {
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) {
            name = uniqueName("profile");
        }
        manager.createProfile(name);
        nameBox.setValue("");
        refresh();
        selected = profiles.indexOf(name);
        setStatus("Created " + name, Ui.SUCCESS);
    }

    private void duplicate(ProfileManager manager) {
        String name = selectedProfile();
        if (name == null) {
            setStatus("Select a profile to duplicate", Ui.WARN);
            return;
        }

        String json = manager.exportJson(name);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        String copy = uniqueName(name + "-copy");
        root.addProperty("name", copy);
        manager.importJson(root.toString());
        refresh();
        selected = profiles.indexOf(copy);
        setStatus("Duplicated to " + copy, Ui.SUCCESS);
    }

    private void delete(ProfileManager manager) {
        String name = selectedProfile();
        if (name == null) {
            setStatus("Select a profile to delete", Ui.WARN);
            return;
        }

        manager.deleteProfile(name);
        refresh();
        setStatus("Deleted " + name, Ui.SUCCESS);
    }

    private void switchProfile(ProfileManager manager) {
        String name = selectedProfile();
        if (name == null) {
            setStatus("Select a profile to switch to", Ui.WARN);
            return;
        }

        manager.switchProfile(name);
        refresh();
        setStatus("Switched to " + name, Ui.SUCCESS);
    }

    private void copy(ProfileManager manager) {
        String name = selectedProfile();
        if (name == null) {
            setStatus("Select a profile to copy", Ui.WARN);
            return;
        }

        minecraft.keyboardHandler.setClipboard(manager.exportJson(name));
        setStatus("Copied " + name + " JSON", Ui.SUCCESS);
    }

    private void paste(ProfileManager manager) {
        String json = minecraft.keyboardHandler.getClipboard();
        if (json == null || json.isBlank()) {
            setStatus("Clipboard is empty", Ui.WARN);
            return;
        }

        manager.importJson(json);
        refresh();
        selected = profiles.indexOf(manager.activeProfile());
        setStatus("Imported profile from clipboard", Ui.SUCCESS);
    }

    private String selectedProfile() {
        return selected >= 0 && selected < profiles.size() ? profiles.get(selected) : null;
    }

    private String uniqueName(String base) {
        String candidate = base;
        int index = 2;
        while (profiles.contains(candidate)) {
            candidate = base + "-" + index++;
        }
        return candidate;
    }

    private void setStatus(String message, int color) {
        status = message;
        statusColor = color;
        statusUntil = System.currentTimeMillis() + 4000L;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (Ui.hover(mouseX, mouseY, listX, listY, listWidth, listHeight) && profiles.size() > visibleRows()) {
            scroll = Ui.clamp(scroll - (int) Math.round(verticalAmount), 0, profiles.size() - visibleRows());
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
