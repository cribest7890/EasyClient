package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

public final class HotbarReserveModule extends EasyModule {
    private LocalPlayer owner;
    private ItemStack last = ItemStack.EMPTY;
    private int slot = -1;

    public HotbarReserveModule() {
        super("hotbarreserve", "Hotbar Reserve", "Select another matching stack when the current one runs out", ModuleCategory.UTILITY);
    }

    @Override protected void onDisable() { owner = null; last = ItemStack.EMPTY; slot = -1; }

    @Override public void onClientTick(ClientTickEvent event) {
        var mc = event.client();
        var p = mc.player;
        if (p == null || mc.gui.screen() != null) { onDisable(); return; }
        var inv = p.getInventory();
        int selected = inv.getSelectedSlot();
        var current = inv.getItem(selected);
        if (owner == p && selected == slot && current.isEmpty() && !last.isEmpty()) {
            for (int i = 0; i < 9; i++) {
                if (ItemStack.isSameItemSameComponents(last, inv.getItem(i))) {
                    inv.setSelectedSlot(i);
                    selected = i;
                    current = inv.getItem(i);
                    break;
                }
            }
        }
        if (current.isEmpty() || !current.isStackable()) last = ItemStack.EMPTY;
        else if (!ItemStack.isSameItemSameComponents(current, last)) last = current.copyWithCount(1);
        owner = p;
        slot = selected;
    }
}
