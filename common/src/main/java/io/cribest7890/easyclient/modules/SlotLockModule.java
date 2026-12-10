package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import net.minecraft.world.entity.player.Inventory;

public final class SlotLockModule extends EasyModule {
    private static SlotLockModule instance;
    private final BooleanSetting[] slots = new BooleanSetting[Inventory.SELECTION_SIZE];

    public SlotLockModule() {
        super("slotlock", "Slot Lock", "Protect selected hotbar slots from drops and inventory clicks", ModuleCategory.UTILITY);
        for (int i = 0; i < slots.length; i++) {
            int number = i + 1;
            slots[i] = addSetting(new BooleanSetting("slot" + number, "Lock hotbar slot " + number, false));
        }
        instance = this;
    }

    public static boolean isLocked(int inventoryIndex) {
        return instance != null && instance.isEnabled() && inventoryIndex >= 0
                && inventoryIndex < instance.slots.length && instance.slots[inventoryIndex].get();
    }
}
