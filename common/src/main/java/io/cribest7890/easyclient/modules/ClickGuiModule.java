package io.cribest7890.easyclient.modules;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import io.cribest7890.easyclient.api.setting.ModeSetting;
import io.cribest7890.easyclient.ui.ClickGuiScreen;
import io.cribest7890.easyclient.ui.Ui;
import net.minecraft.client.Minecraft;

public final class ClickGuiModule extends EasyModule {
    private static ClickGuiModule instance;

    private final KeybindSetting openKey = addSetting(new KeybindSetting(
            "Open Key",
            "Keyboard key that opens the EasyClient interface.",
            InputConstants.KEY_RSHIFT
    ));
    private final ModeSetting uiMode = addSetting(new ModeSetting(
            "UI Mode",
            "Static keeps the interface still; Dynamic adds animated panels and transitions.",
            "Static",
            "Static",
            "Dynamic"
    ));

    private final ModeSetting theme = addSetting(new ModeSetting("Theme", "Palette used by the EasyClient menus.",
            "Classic", "Classic", "Ocean", "Ember", "Custom"));
    private final ColorSetting accent = addSetting(new ColorSetting("Custom Accent", "Highlight color for the Custom theme.", 0xFF8B5CF6));
    private final ColorSetting surface = addSetting(new ColorSetting("Custom Panel", "Panel color and opacity for the Custom theme.", 0xF01A1C24));
    private final ColorSetting text = addSetting(new ColorSetting("Custom Text", "Label color for the Custom theme.", 0xFFF2F3F7));

    public ClickGuiModule() {
        super("clickgui", "ClickGUI", "Opens the EasyClient module interface.", ModuleCategory.UTILITY);
        instance = this;
        theme.onChange(value -> refreshTheme());
        accent.onChange(value -> refreshTheme());
        surface.onChange(value -> refreshTheme());
        text.onChange(value -> refreshTheme());
        refreshTheme();
    }

    private void refreshTheme() {
        switch (theme.get()) {
            case "Ocean" -> Ui.applyPalette(0xFF176B87, 0xF012242E, 0xFFEDFAFF);
            case "Ember" -> Ui.applyPalette(0xFFA44426, 0xF02D1D1A, 0xFFFFF3E8);
            case "Custom" -> Ui.applyPalette(accent.getColor(), surface.getColor(), text.getColor());
            default -> Ui.resetPalette();
        }
    }

    public static ClickGuiModule instance() {
        return instance;
    }

    public int openKey() {
        return openKey.get();
    }

    public boolean isDynamic() {
        return "Dynamic".equals(uiMode.get());
    }

    public ModeSetting uiMode() {
        return uiMode;
    }

    @Override
    public void onKeyInput(KeyInputEvent event) {
        if (!event.isPressed() || event.key() != openKey.get()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.gui == null) {
            return;
        }

        if (minecraft.gui.screen() == null) {
            minecraft.gui.setScreen(new ClickGuiScreen());
            event.cancel();
        }
    }
}
