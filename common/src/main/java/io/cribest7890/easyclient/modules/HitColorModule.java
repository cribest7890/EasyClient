package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.setting.ColorSetting;

public final class HitColorModule extends EasyModule {
    private static HitColorModule instance;

    private final ColorSetting hitColor;

    public HitColorModule() {
        super("hitcolor", "Hit Color", "Changes the red damage tint on entities", ModuleCategory.PVP);
        this.hitColor = addSetting(new ColorSetting("hitColor", "Damage tint color", 0xFFFF5A5A));
        instance = this;
    }

    public static HitColorModule instance() {
        return instance;
    }

    public int color() {
        return hitColor.get();
    }
}
