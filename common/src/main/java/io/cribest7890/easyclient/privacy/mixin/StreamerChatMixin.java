package io.cribest7890.easyclient.privacy.mixin;

import io.cribest7890.easyclient.modules.StreamerModeModule;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class StreamerChatMixin {
    // Don't open an invisible editor: history, hover text and command suggestions can all expose names.
    @Inject(method = "openChatScreen", at = @At("HEAD"), cancellable = true)
    private void easyclient$blockChatEditor(CallbackInfo ci) {
        if (StreamerModeModule.active()) ci.cancel();
    }
}
