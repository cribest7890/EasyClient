package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.setting.BooleanSetting;

public final class CapeModule extends EasyModule {
    private static CapeModule instance;

    private final BooleanSetting keepVanilla;

    public CapeModule() {
        super("cape", "Capes", "Shows your selected EasyClient cape", ModuleCategory.UTILITY);
        this.keepVanilla = addSetting(new BooleanSetting(
                "keepVanilla",
                "Keep Mojang or OptiFine capes when present",
                false
        ));
        instance = this;
    }

    public static CapeModule instance() {
        return instance;
    }

    public boolean keepVanilla() {
        return keepVanilla.get();
    }
}
