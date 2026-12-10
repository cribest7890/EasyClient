package io.cribest7890.easyclient.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import io.cribest7890.easyclient.api.setting.ModeSetting;
import io.cribest7890.easyclient.api.setting.NumberSetting;
import io.cribest7890.easyclient.api.setting.Setting;
import io.cribest7890.easyclient.api.setting.StringSetting;
import io.cribest7890.easyclient.modules.ClickGuiModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ClickGuiScreen extends Screen {
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFE5E7EB, 0xFF9CA3AF, 0xFF4B5563,
            0xFF111827, 0xFFF87171, 0xFFFB923C, 0xFFFBBF24,
            0xFF4ADE80, 0xFF22D3EE, 0xFF60A5FA, 0xFF8B5CF6,
            0xFFF472B6, 0xFFA3E635, 0xFFF97316, 0xFFEF4444
    };

    private final List<CardLayout> cards = new ArrayList<>();
    private final Map<String, Float> hoverProgress = new HashMap<>();
    private final Map<String, Float> toggleProgress = new HashMap<>();

    private ModuleCategory category = ModuleCategory.PVP;
    private String searchQuery = "";
    private String expandedId = "";
    private int scrollOffset;
    private int maxScroll;
    private float openProgress;

    private EditBox searchBox;
    private Button keyConflicts;
    private NumberSetting draggingNumber;
    private int numberDragX;
    private int numberDragWidth;
    private boolean draggingScrollbar;
    private KeybindSetting bindingKey;
    private ColorSetting openColor;
    private StringSetting editingText;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listX;
    private int listY;
    private int listWidth;
    private int listHeight;
    private int scrollbarX;
    private int scrollbarY;
    private int scrollbarHeight;
    private int colorPaletteX;
    private int colorPaletteY;
    private int alphaSliderY;

    public ClickGuiScreen() {
        super(Component.literal("EasyClient"));
    }

    @Override
    protected void init() {
        clearWidgets();
        openColor = null;
        draggingNumber = null;
        bindingKey = null;
        editingText = null;

        panelWidth = Math.min(486, width - 24);
        panelHeight = Math.min(334, height - 24);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        listX = panelX + 104;
        listY = panelY + 72;
        listWidth = panelWidth - 116;
        listHeight = panelHeight - 124;
        scrollbarX = listX + listWidth + 4;
        scrollbarY = listY;

        searchBox = new EditBox(font, listX + 4, listY - 24, listWidth - 8, 18, Component.literal("Search"));
        searchBox.setHint(Component.literal("Search modules..."));
        searchBox.setValue(searchQuery);
        searchBox.setBordered(false);
        searchBox.setTextColor(Ui.TEXT);
        searchBox.setResponder(value -> {
            searchQuery = value == null ? "" : value;
            scrollOffset = 0;
            rebuildCards();
        });
        addRenderableWidget(searchBox);
        keyConflicts = addRenderableWidget(Button.builder(Component.literal("Key conflicts"),
                button -> minecraft.gui.setScreen(new KeybindConflictScreen(this)))
                .bounds(panelX + 108, animatedPanelY() + 8, 78, 18).build());

        rebuildCards();
        if (!isDynamic()) {
            openProgress = 1.0F;
        }
    }

    private boolean isDynamic() {
        ClickGuiModule module = ClickGuiModule.instance();
        return module != null && module.isDynamic();
    }

    private int animatedPanelY() {
        return panelY + Math.round((1.0F - openProgress) * 10.0F);
    }

    private void rebuildCards() {
        cards.clear();
        List<EasyModule> visible = visibleModules();
        int y = listY + 4 - scrollOffset;
        for (EasyModule module : visible) {
            int cardHeight = 27 + (module.id().equals(expandedId) ? settingsHeight(module) : 0);
            cards.add(new CardLayout(module, listX, y, listWidth - 8, cardHeight));
            y += cardHeight + 4;
        }

        int totalHeight = Math.max(0, y - (listY + 4) + scrollOffset);
        maxScroll = Math.max(0, totalHeight - listHeight);
        scrollOffset = Ui.clamp(scrollOffset, 0, maxScroll);
        if (maxScroll == 0) {
            scrollOffset = 0;
        }
    }

    private List<EasyModule> visibleModules() {
        if (EasyClientCore.moduleManager() == null) {
            return List.of();
        }

        String query = searchQuery.trim().toLowerCase(Locale.ROOT);
        return EasyClientCore.moduleManager().modules().stream()
                .filter(module -> module.category() == category)
                .filter(module -> query.isEmpty()
                        || module.name().toLowerCase(Locale.ROOT).contains(query)
                        || module.description().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(EasyModule::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private int settingsHeight(EasyModule module) {
        int height = 6;
        for (Setting<?> setting : module.settings()) {
            height += rowHeight(setting);
        }
        return height + 4;
    }

    private int rowHeight(Setting<?> setting) {
        if (setting instanceof BooleanSetting) {
            return 20;
        }
        if (setting instanceof NumberSetting) {
            return 28;
        }
        if (setting instanceof ColorSetting colorSetting) {
            return setting == openColor ? 76 : 24;
        }
        if (setting instanceof KeybindSetting) {
            return 22;
        }
        if (setting instanceof StringSetting) {
            return 22;
        }
        return 24;
    }

    @Override
    public void tick() {
        super.tick();

        float speed = isDynamic() ? 0.22F : 1.0F;
        openProgress += (1.0F - openProgress) * speed;
        if (!isDynamic()) {
            openProgress = 1.0F;
        }

        double mouseX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double mouseY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());

        for (CardLayout card : cards) {
            String id = card.module.id();
            float hoverTarget = Ui.hover(mouseX, mouseY, card.x, card.y, card.width, 27) ? 1.0F : 0.0F;
            hoverProgress.merge(id, hoverTarget, (current, target) -> current + (target - current) * speed);
            float toggleTarget = card.module.isEnabled() ? 1.0F : 0.0F;
            toggleProgress.merge(id, toggleTarget, (current, target) -> current + (target - current) * speed);
        }

        rebuildCards();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        searchBox.setTextColor(Ui.TEXT);
        int py = animatedPanelY();
        keyConflicts.setY(py + 8);
        Ui.panel(graphics, panelX, py, panelWidth, panelHeight);

        graphics.fill(panelX + 10, py + 12, panelX + 13, py + 24, Ui.ACCENT);
        graphics.text(font, "EasyClient", panelX + 19, py + 13, Ui.TEXT);
        graphics.text(font, "26.3", panelX + 19 + font.width("EasyClient") + 8, py + 14, Ui.TEXT_DIM);

        String mode = ClickGuiModule.instance() == null ? "Static" : ClickGuiModule.instance().uiMode().get();
        int modeWidth = font.width(mode) + 16;
        int modeX = panelX + panelWidth - modeWidth - 34;
        boolean modeHovered = Ui.hover(mouseX, mouseY, modeX, py + 9, modeWidth, 18);
        Ui.button(graphics, font, modeX, py + 9, modeWidth, 18, mode, modeHovered, true);

        boolean closeHovered = Ui.hover(mouseX, mouseY, panelX + panelWidth - 24, py + 9, 16, 16);
        graphics.fill(panelX + panelWidth - 24, py + 9, panelX + panelWidth - 8, py + 25,
                closeHovered ? Ui.DANGER : Ui.PANEL_ALT);
        graphics.text(font, "x", panelX + panelWidth - 19, py + 13, Ui.TEXT);

        drawCategoryTabs(graphics, mouseX, mouseY, py);
        drawSearchFrame(graphics, py);
        drawCards(graphics, mouseX, mouseY, py);
        drawScrollbar(graphics, py);
        drawNavigation(graphics, mouseX, mouseY, py);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawCategoryTabs(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int py) {
        int tabX = panelX + 10;
        int tabY = py + 38;
        int tabWidth = 84;
        int tabHeight = categoryStep() - 2;

        for (ModuleCategory value : ModuleCategory.values()) {
            boolean selected = value == category;
            boolean hovered = Ui.hover(mouseX, mouseY, tabX, tabY, tabWidth, tabHeight);
            int fill = selected ? Ui.ACCENT : hovered ? Ui.PANEL_HOVER : Ui.PANEL_ALT;
            graphics.fill(tabX, tabY, tabX + tabWidth, tabY + tabHeight, fill);
            graphics.text(font, categoryName(value), tabX + 8, tabY + (tabHeight - 8) / 2, selected || hovered ? Ui.TEXT : Ui.TEXT_DIM);
            tabY += categoryStep();
        }
    }

    private int categoryStep() { return Math.max(11, Math.min(28, (panelHeight - 74) / ModuleCategory.values().length)); }

    private String categoryName(ModuleCategory value) {
        return switch (value) {
            case PVP -> "Combat";
            case HUD -> "HUD";
            case RENDER -> "Render";
            case UTILITY -> "Utility";
            case WORLD -> "World";
            case TRAVEL -> "Travel";
            case INVENTORY -> "Inventory";
            case ALERTS -> "Alerts";
            case CONTROLS -> "Controls";
        };
    }

    private void drawSearchFrame(GuiGraphicsExtractor graphics, int py) {
        int searchY = listY - 25;
        graphics.fill(listX, searchY, listX + listWidth, searchY + 20, Ui.PANEL_ALT);
    }

    private void drawCards(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int py) {
        graphics.enableScissor(listX, listY, listX + listWidth, listY + listHeight);

        if (cards.isEmpty()) {
            graphics.text(font, "No modules found", listX + 8, listY + 10, Ui.TEXT_DIM);
        }

        for (CardLayout card : cards) {
            if (card.y + card.height < listY || card.y > listY + listHeight) {
                continue;
            }
            drawCard(graphics, card, mouseX, mouseY);
        }

        graphics.disableScissor();
    }

    private void drawCard(GuiGraphicsExtractor graphics, CardLayout card, int mouseX, int mouseY) {
        EasyModule module = card.module;
        String id = module.id();
        float hover = hoverProgress.getOrDefault(id, 0.0F);
        float toggle = toggleProgress.getOrDefault(id, module.isEnabled() ? 1.0F : 0.0F);
        boolean enabled = module.isEnabled();

        int background = enabled
                ? Ui.lerpColor(Ui.PANEL_ALT, Ui.ACCENT_DARK, 0.24F + hover * 0.12F)
                : Ui.lerpColor(Ui.PANEL_ALT, Ui.PANEL_HOVER, hover);
        graphics.fill(card.x, card.y, card.x + card.width, card.y + card.height, background);

        if (enabled) {
            graphics.fill(card.x, card.y, card.x + 3, card.y + 27, Ui.ACCENT);
        }

        int textColor = enabled ? Ui.TEXT : Ui.TEXT_DIM;
        graphics.text(font, module.name(), card.x + 10, card.y + 5, textColor);
        graphics.text(font, module.description(), card.x + 10, card.y + 15, Ui.TEXT_DIM);

        int toggleX = card.x + card.width - 66;
        Ui.toggle(graphics, toggleX, card.y + 9, 28, 10, enabled, toggle);

        int gearX = card.x + card.width - 28;
        boolean gearHovered = Ui.hover(mouseX, mouseY, gearX, card.y + 5, 18, 17);
        graphics.fill(gearX, card.y + 5, gearX + 18, card.y + 22, gearHovered ? Ui.PANEL_HOVER : Ui.PANEL_ALT);
        graphics.text(font, expandedId.equals(id) ? "-" : "+", gearX + 6, card.y + 9, Ui.TEXT);

        if (expandedId.equals(id)) {
            drawSettings(graphics, card, mouseX, mouseY);
        }
    }

    private void drawSettings(GuiGraphicsExtractor graphics, CardLayout card, int mouseX, int mouseY) {
        int y = card.y + 30;
        int rowX = card.x + 8;
        int rowWidth = card.width - 16;

        for (Setting<?> setting : card.module.settings()) {
            int height = rowHeight(setting);
            boolean hovered = Ui.hover(mouseX, mouseY, rowX, y, rowWidth, Math.min(height, 24));
            if (hovered) {
                graphics.fill(rowX, y, rowX + rowWidth, y + Math.min(height, 24), 0x302B2F3D);
            }

            graphics.text(font, setting.name(), rowX + 4, y + 6, Ui.TEXT_DIM);

            if (setting instanceof BooleanSetting booleanSetting) {
                float progress = toggleProgress.getOrDefault(settingKey(card.module, setting),
                        booleanSetting.get() ? 1.0F : 0.0F);
                Ui.toggle(graphics, rowX + rowWidth - 32, y + 5, 28, 10, booleanSetting.get(), progress);
            } else if (setting instanceof NumberSetting numberSetting) {
                drawNumber(graphics, card, numberSetting, rowX, y, rowWidth);
            } else if (setting instanceof ModeSetting modeSetting) {
                drawMode(graphics, modeSetting, rowX, y, rowWidth);
            } else if (setting instanceof ColorSetting colorSetting) {
                drawColor(graphics, colorSetting, rowX, y, rowWidth);
            } else if (setting instanceof KeybindSetting keybindSetting) {
                String label = bindingKey == keybindSetting ? "Press a key..." : keybindSetting.getKeyName();
                graphics.text(font, label, rowX + rowWidth - font.width(label) - 4, y + 6,
                        bindingKey == keybindSetting ? Ui.WARN : Ui.TEXT);
            } else if (setting instanceof StringSetting stringSetting) {
                String label = stringSetting.get();
                if (editingText == stringSetting) {
                    label += "_";
                }
                int maxTextWidth = Math.max(20, rowWidth - 92);
                while (font.width(label) > maxTextWidth && label.length() > 1) {
                    label = label.substring(0, label.length() - 1);
                }
                graphics.text(font, label, rowX + rowWidth - font.width(label) - 4, y + 6,
                        editingText == stringSetting ? Ui.WARN : Ui.TEXT);
            } else {
                String value = String.valueOf(setting.get());
                graphics.text(font, value, rowX + rowWidth - font.width(value) - 4, y + 6, Ui.TEXT);
            }

            y += height;
        }
    }

    private void drawNumber(GuiGraphicsExtractor graphics, CardLayout card, NumberSetting setting,
                            int rowX, int y, int rowWidth) {
        int trackX = rowX + Math.min(142, rowWidth / 2);
        int trackWidth = rowWidth - (trackX - rowX) - 10;
        int trackY = y + 16;
        double progress = (setting.get() - setting.min()) / Math.max(0.0001D, setting.max() - setting.min());
        int handleX = trackX + (int) Math.round(Ui.clamp(progress, 0.0D, 1.0D) * trackWidth);

        graphics.fill(trackX, trackY, trackX + trackWidth, trackY + 3, Ui.PANEL_ALT);
        graphics.fill(trackX, trackY, handleX, trackY + 3, Ui.ACCENT);
        graphics.fill(handleX - 3, trackY - 3, handleX + 3, trackY + 6, Ui.TEXT);

        String value = String.format(Locale.ROOT, "%.2f", setting.get());
        graphics.text(font, value, rowX + rowWidth - font.width(value) - 4, y + 5, Ui.TEXT);
    }

    private void drawMode(GuiGraphicsExtractor graphics, ModeSetting setting, int rowX, int y, int rowWidth) {
        int leftX = rowX + rowWidth - 108;
        graphics.text(font, "<", leftX, y + 6, Ui.TEXT_DIM);
        String value = setting.get();
        graphics.text(font, value, leftX + 14, y + 6, Ui.TEXT);
        graphics.text(font, ">", rowX + rowWidth - 12, y + 6, Ui.TEXT_DIM);
    }

    private void drawColor(GuiGraphicsExtractor graphics, ColorSetting setting, int rowX, int y, int rowWidth) {
        int swatchX = rowX + rowWidth - 42;
        graphics.fill(swatchX, y + 4, swatchX + 30, y + 18, setting.get());
        graphics.text(font, setting.getHex(), rowX + 90, y + 7, Ui.TEXT_DIM);

        if (setting != openColor) {
            return;
        }

        colorPaletteX = swatchX - 108;
        colorPaletteY = y + 24;
        int swatchSize = 13;
        int gap = 2;
        for (int index = 0; index < PALETTE.length; index++) {
            int column = index % 8;
            int row = index / 8;
            int x = colorPaletteX + column * (swatchSize + gap);
            int py = colorPaletteY + row * (swatchSize + gap);
            graphics.fill(x, py, x + swatchSize, py + swatchSize, PALETTE[index]);
        }

        alphaSliderY = colorPaletteY + 2 * (swatchSize + gap) + 4;
        graphics.fill(colorPaletteX, alphaSliderY, colorPaletteX + 128, alphaSliderY + 5, Ui.PANEL_ALT);
        int alphaX = colorPaletteX + Math.round(setting.getAlpha() / 255.0F * 128.0F);
        graphics.fill(colorPaletteX, alphaSliderY, alphaX, alphaSliderY + 5, Ui.ACCENT);
        graphics.text(font, "A " + setting.getAlpha(), colorPaletteX + 132, alphaSliderY - 2, Ui.TEXT_DIM);
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics, int py) {
        if (maxScroll <= 0) {
            return;
        }

        scrollbarHeight = listHeight;
        graphics.fill(scrollbarX, scrollbarY, scrollbarX + 3, scrollbarY + scrollbarHeight, Ui.PANEL_ALT);
        int thumbHeight = Math.max(18, (int) ((long) scrollbarHeight * listHeight / (listHeight + maxScroll)));
        int thumbY = scrollbarY + (scrollbarHeight - thumbHeight) * scrollOffset / Math.max(1, maxScroll);
        graphics.fill(scrollbarX, thumbY, scrollbarX + 3, thumbY + thumbHeight, Ui.ACCENT);
    }

    private void drawNavigation(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int py) {
        int y = py + panelHeight - 32;
        int gap = 5;
        int buttonWidth = (panelWidth - 24 - gap * 4) / 5;
        int x = panelX + 12;
        String[] labels = {"HUD Editor", "OCS Builder", "Profiles", "Packs", "Capes"};

        for (int index = 0; index < labels.length; index++) {
            boolean hovered = Ui.hover(mouseX, mouseY, x, y, buttonWidth, 20);
            Ui.button(graphics, font, x, y, buttonWidth, 20, labels[index], hovered, false);
            x += buttonWidth + gap;
        }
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
        int py = animatedPanelY();

        if (Ui.hover(mouseX, mouseY, panelX + panelWidth - 24, py + 9, 16, 16)) {
            onClose();
            return true;
        }

        String mode = ClickGuiModule.instance() == null ? "Static" : ClickGuiModule.instance().uiMode().get();
        int modeWidth = font.width(mode) + 16;
        int modeX = panelX + panelWidth - modeWidth - 34;
        if (Ui.hover(mouseX, mouseY, modeX, py + 9, modeWidth, 18)) {
            if (ClickGuiModule.instance() != null) {
                ClickGuiModule.instance().uiMode().cycle();
            }
            return true;
        }

        int tabX = panelX + 10;
        int tabY = py + 38;
        for (ModuleCategory value : ModuleCategory.values()) {
            if (Ui.hover(mouseX, mouseY, tabX, tabY, 84, categoryStep() - 2)) {
                category = value;
                scrollOffset = 0;
                expandedId = "";
                openColor = null;
                bindingKey = null;
                editingText = null;
                rebuildCards();
                return true;
            }
            tabY += categoryStep();
        }

        if (maxScroll > 0 && Ui.hover(mouseX, mouseY, scrollbarX - 2, scrollbarY, 8, listHeight)) {
            draggingScrollbar = true;
            updateScrollbar(mouseY);
            return true;
        }

        if (mouseY >= listY && mouseY < listY + listHeight) {
            for (CardLayout card : cards) {
                if (!Ui.hover(mouseX, mouseY, card.x, card.y, card.width, card.height)) {
                    continue;
                }

                int gearX = card.x + card.width - 28;
                if (Ui.hover(mouseX, mouseY, gearX, card.y + 5, 18, 17)) {
                    expandedId = expandedId.equals(card.module.id()) ? "" : card.module.id();
                    openColor = null;
                    bindingKey = null;
                    editingText = null;
                    draggingNumber = null;
                    rebuildCards();
                    return true;
                }

                if (mouseY < card.y + 27) {
                    card.module.toggle();
                    return true;
                }

                if (expandedId.equals(card.module.id()) && handleSettingsClick(card, mouseX, mouseY)) {
                    return true;
                }
            }
        }

        int navY = py + panelHeight - 32;
        int gap = 5;
        int buttonWidth = (panelWidth - 24 - gap * 4) / 5;
        int navX = panelX + 12;
        for (int index = 0; index < 5; index++) {
            if (Ui.hover(mouseX, mouseY, navX, navY, buttonWidth, 20)) {
                openNavigation(index);
                return true;
            }
            navX += buttonWidth + gap;
        }

        return false;
    }

    private boolean handleSettingsClick(CardLayout card, double mouseX, double mouseY) {
        int y = card.y + 30;
        int rowX = card.x + 8;
        int rowWidth = card.width - 16;

        for (Setting<?> setting : card.module.settings()) {
            int height = rowHeight(setting);

            if (setting instanceof ColorSetting colorSetting && colorSetting == openColor) {
                int swatchSize = 13;
                int gap = 2;
                for (int index = 0; index < PALETTE.length; index++) {
                    int column = index % 8;
                    int row = index / 8;
                    int x = colorPaletteX + column * (swatchSize + gap);
                    int py = colorPaletteY + row * (swatchSize + gap);
                    if (Ui.hover(mouseX, mouseY, x, py, swatchSize, swatchSize)) {
                        colorSetting.set((colorSetting.getAlpha() << 24) | (PALETTE[index] & 0x00FFFFFF));
                        return true;
                    }
                }

                if (Ui.hover(mouseX, mouseY, colorPaletteX, alphaSliderY - 3, 128, 12)) {
                    int alpha = (int) Math.round(Ui.clamp((mouseX - colorPaletteX) / 128.0D, 0.0D, 1.0D) * 255.0D);
                    colorSetting.set((alpha << 24) | (colorSetting.get() & 0x00FFFFFF));
                    return true;
                }
            }

            if (!Ui.hover(mouseX, mouseY, rowX, y, rowWidth, Math.min(height, 24))) {
                y += height;
                continue;
            }

            if (setting instanceof BooleanSetting booleanSetting) {
                booleanSetting.toggle();
                return true;
            }

            if (setting instanceof NumberSetting numberSetting) {
                draggingNumber = numberSetting;
                numberDragX = rowX + Math.min(142, rowWidth / 2);
                numberDragWidth = rowWidth - (numberDragX - rowX) - 10;
                updateNumber(mouseX);
                return true;
            }

            if (setting instanceof ModeSetting modeSetting) {
                int leftX = rowX + rowWidth - 108;
                if (mouseX >= leftX && mouseX < leftX + 12) {
                    modeSetting.cycleBack();
                } else {
                    modeSetting.cycle();
                }
                return true;
            }

            if (setting instanceof ColorSetting colorSetting) {
                openColor = openColor == colorSetting ? null : colorSetting;
                return true;
            }

            if (setting instanceof KeybindSetting keybindSetting) {
                bindingKey = keybindSetting;
                return true;
            }

            if (setting instanceof StringSetting stringSetting) {
                editingText = stringSetting;
                bindingKey = null;
                return true;
            }

            y += height;
        }

        return false;
    }

    private void updateNumber(double mouseX) {
        if (draggingNumber == null) {
            return;
        }

        double progress = Ui.clamp((mouseX - numberDragX) / Math.max(1.0D, numberDragWidth), 0.0D, 1.0D);
        draggingNumber.set(draggingNumber.min() + progress * (draggingNumber.max() - draggingNumber.min()));
    }

    private void updateScrollbar(double mouseY) {
        if (maxScroll <= 0) {
            return;
        }

        int thumbHeight = Math.max(18, (int) ((long) listHeight * listHeight / (listHeight + maxScroll)));
        double progress = Ui.clamp((mouseY - scrollbarY - thumbHeight / 2.0D)
                / Math.max(1.0D, listHeight - thumbHeight), 0.0D, 1.0D);
        scrollOffset = (int) Math.round(progress * maxScroll);
        rebuildCards();
    }

    private void openNavigation(int index) {
        EasyClientCore.saveConfig();
        switch (index) {
            case 0 -> minecraft.gui.setScreen(new HudEditorScreen());
            case 1 -> minecraft.gui.setScreen(new OcsEditorScreen());
            case 2 -> minecraft.gui.setScreen(new ProfileScreen());
            case 3 -> minecraft.gui.setScreen(new ResourcePackDownloaderScreen());
            case 4 -> minecraft.gui.setScreen(new CapeScreen());
            default -> {
            }
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingNumber != null) {
            updateNumber(event.x());
            return true;
        }

        if (draggingScrollbar) {
            updateScrollbar(event.y());
            return true;
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingNumber != null || draggingScrollbar) {
            draggingNumber = null;
            draggingScrollbar = false;
            return true;
        }

        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (Ui.hover(mouseX, mouseY, listX, listY, listWidth, listHeight) && maxScroll > 0) {
            scrollOffset = Ui.clamp(scrollOffset - (int) Math.round(verticalAmount * 24.0D), 0, maxScroll);
            rebuildCards();
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (bindingKey != null) {
            if (event.key() == InputConstants.KEY_ESCAPE) {
                bindingKey = null;
            } else {
                bindingKey.set(event.key());
                bindingKey = null;
            }
            return true;
        }

        if (editingText != null) {
            if (event.key() == InputConstants.KEY_ESCAPE || event.key() == InputConstants.KEY_RETURN) {
                editingText = null;
            } else if (event.key() == InputConstants.KEY_BACKSPACE) {
                String value = editingText.get();
                if (!value.isEmpty()) {
                    editingText.set(value.substring(0, value.length() - 1));
                }
            }
            return true;
        }

        ClickGuiModule module = ClickGuiModule.instance();
        if (module != null && event.key() == module.openKey()) {
            onClose();
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (editingText != null) {
            if (event.isAllowedChatCharacter()) {
                editingText.set(editingText.get() + event.codepointAsString());
            }
            return true;
        }

        return super.charTyped(event);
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

    private String settingKey(EasyModule module, Setting<?> setting) {
        return module.id() + "." + setting.name();
    }

    private record CardLayout(EasyModule module, int x, int y, int width, int height) {
    }
}
