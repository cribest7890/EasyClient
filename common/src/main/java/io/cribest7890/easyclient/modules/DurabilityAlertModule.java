package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.setting.NumberSetting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class DurabilityAlertModule extends EasyModule {
    private final NumberSetting threshold = addSetting(new NumberSetting("threshold", "Warn at or below this percent", 10, 1, 50, 1));
    private net.minecraft.world.item.Item warned;

    public DurabilityAlertModule() {
        super("durabilityalert", "Durability Alert", "Warn locally before a held tool breaks", ModuleCategory.UTILITY);
    }

    @Override protected void onDisable() { warned = null; }

    @Override public void onClientTick(ClientTickEvent event) {
        var mc = event.client();
        var stack = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
        int left = stack.getMaxDamage() - stack.getDamageValue();
        if (!stack.isDamageableItem() || 100d * left > threshold.get() * stack.getMaxDamage()) {
            warned = null;
        } else if (warned != stack.getItem()) {
            warned = stack.getItem();
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal(stack.getHoverName().getString() + ": " + left + " durability remaining"));
        }
    }
}
