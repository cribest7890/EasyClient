package io.cribest7890.easyclient.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

final class KeybindConflictScreen extends Screen {
    private static final String PICK = "Select an EasyClient action to change its key.";
    private static final String CAPTURE = "Press a key. Delete clears; Esc cancels.";
    private final Screen parent;
    private KeybindSetting editing;
    private int page;
    private String summary = "";
    private String gameNarration = "";

    KeybindConflictScreen(Screen parent) {
        super(Component.literal("Keybind Conflict Checker"));
        this.parent = parent;
    }

    private List<String> matchingControls(int code) {
        var key = InputConstants.Type.KEYBOARD.getOrCreate(code);
        List<String> names = new ArrayList<>();
        for (KeyMapping mapping : minecraft.options.keyMappings) {
            if (mapping.matches(key)) names.add(Component.translatable(mapping.getName()).getString());
        }
        return names;
    }

    @Override
    protected void init() {
        clearFocus();
        clearWidgets();
        editing = null;
        var index = new KeybindConflicts.Index<KeybindSetting>();
        var manager = EasyClientCore.moduleManager();
        if (manager != null) {
            for (var module : manager.modules()) {
                for (var setting : module.settings()) {
                    if (setting instanceof KeybindSetting key) {
                        index.addClient(key.get(), module.name() + " / " + key.name(), key);
                    }
                }
            }
        }

        var groups = index.groups(this::matchingControls);
        int capacity = Math.max(1, (height - 94) / 22);
        int total = groups.stream().mapToInt(group -> group.actions().size()).sum();
        int pages = Math.max(1, Math.ceilDiv(total, capacity));
        page = Math.clamp(page, 0, pages - 1);
        summary = total == 0 ? "No key conflicts" : "Conflicting keys: " + groups.size() + "   |   Page " + (page + 1) + " / " + pages;
        int w = Math.min(420, width - 24);
        int x = (width - w) / 2;
        int row = 0;
        List<String> gameRows = new ArrayList<>();
        for (var group : groups) {
            String key = InputConstants.Type.KEYBOARD.getOrCreate(group.key()).getDisplayName().getString();
            for (var action : group.actions()) {
                int i = row++ - page * capacity;
                if (i < 0 || i >= capacity) continue;
                String label = key + "  -  " + (action.target() == null ? "Minecraft: " : "") + action.name();
                Button button = addRenderableWidget(Button.builder(Component.literal(label), b -> {
                    editing = action.target();
                    b.setMessage(Component.literal("Press a key: " + action.name()));
                    scheduleNarration();
                }).bounds(x, 58 + i * 22, w, 20).build());
                if (action.target() == null) {
                    button.active = false;
                    gameRows.add(label);
                }
            }
        }
        gameNarration = String.join(". ", gameRows);
        int footer = height - 28;
        int bw = Math.min(88, (w - 8) / 3);
        addRenderableWidget(Button.builder(Component.literal("Previous"), b -> changePage(-1))
                .bounds(x, footer, bw, 20).build()).active = page > 0;
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds((width - bw) / 2, footer, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), b -> changePage(1))
                .bounds(x + w - bw, footer, bw, 20).build()).active = page + 1 < pages;
    }

    private void changePage(int delta) {
        page += delta;
        init();
        setInitialFocus();
        scheduleNarration();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return editing != null || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (editing == null) return super.keyPressed(event);
        if (event.key() <= 0) return true;
        if (event.key() != InputConstants.KEY_ESCAPE) {
            editing.set(event.key() == InputConstants.KEY_DELETE ? -1 : event.key());
            EasyClientCore.saveConfig();
        }
        changePage(0);
        return true;
    }

    @Override
    public Component getNarrationMessage() {
        return Component.literal(getTitle().getString() + ". " + summary + ". " + (editing == null ? PICK : CAPTURE) + " " + gameNarration);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = (width - Math.min(420, width - 24)) / 2;
        graphics.text(font, getTitle(), x, 10, Ui.TEXT);
        graphics.text(font, summary, x, 26, Ui.TEXT);
        graphics.text(font, editing == null ? PICK : CAPTURE, x, 42, Ui.TEXT_DIM);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
