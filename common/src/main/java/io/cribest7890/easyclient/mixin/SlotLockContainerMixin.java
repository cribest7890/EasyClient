package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.modules.SlotLockModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AbstractContainerScreen.class, CreativeModeInventoryScreen.class})
public abstract class SlotLockContainerMixin {
    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
            at = @At("HEAD"), cancellable = true)
    private void easyclient$guardSlotAction(Slot slot, int menuIndex, int button, ContainerInput input, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        if (slot instanceof SlotLockCreativeSlotAccess wrapper) slot = wrapper.easyclient$slotLockTarget();
        boolean lockedSource = slot != null && slot.container == player.getInventory()
                && SlotLockModule.isLocked(slot.getContainerSlot());
        // SWAP's button identifies its other endpoint; offhand is not a hotbar index.
        if (lockedSource || (input == ContainerInput.SWAP && SlotLockModule.isLocked(button))) ci.cancel();
    }
}
