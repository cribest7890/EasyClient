package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.modules.SlotLockModule;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class SlotLockGameplayMixin {
    // Vanilla has already processed hotbar selection here. Drain both pending actions
    // before the swap/drop loops, so neither can fire later when the player unlocks.
    @Inject(method = "handleKeybinds", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keySwapOffhand:Lnet/minecraft/client/KeyMapping;"))
    private void easyclient$discardLockedActions(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player == null || !SlotLockModule.isLocked(mc.player.getInventory().getSelectedSlot())) return;
        while (mc.options.keySwapOffhand.consumeClick()) { /* drain */ }
        while (mc.options.keyDrop.consumeClick()) { /* drain */ }
    }
}
