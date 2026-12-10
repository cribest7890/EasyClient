package io.cribest7890.easyclient.privacy.mixin;

import io.cribest7890.easyclient.modules.StreamerModeModule;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class StreamerHudMixin {
    // These surfaces contain arbitrary server text. Skip extraction instead of matching usernames.
    @Inject(method = {"extractDebugOverlay", "extractChat", "extractTabList", "extractScoreboardSidebar",
            "extractTitle", "extractOverlayMessage", "extractBossOverlay"}, at = @At("HEAD"), cancellable = true, require = 7)
    private void easyclient$hidePrivateHud(CallbackInfo ci) {
        if (StreamerModeModule.active()) ci.cancel();
    }
}
