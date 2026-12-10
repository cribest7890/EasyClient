package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;

public final class FullbrightModule extends EasyModule {
    private static FullbrightModule instance;

    public FullbrightModule() {
        super("fullbright", "Fullbright", "Removes world darkness without changing your gamma setting", ModuleCategory.RENDER);
        instance = this;
    }

    public static FullbrightModule instance() {
        return instance;
    }
}
