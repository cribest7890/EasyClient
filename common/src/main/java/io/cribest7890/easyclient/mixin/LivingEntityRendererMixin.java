package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.modules.HitColorModule;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true)
    private void easyclient$replaceHitTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> callbackInfo) {
        HitColorModule module = HitColorModule.instance();
        if (module != null && module.isEnabled() && state.hasRedOverlay) {
            callbackInfo.setReturnValue(module.color());
        }
    }

    @Inject(method = "getOverlayCoords", at = @At("RETURN"), cancellable = true)
    private static void easyclient$removeRedOverlay(LivingEntityRenderState state, float whiteOverlayProgress,
                                                    CallbackInfoReturnable<Integer> callbackInfo) {
        HitColorModule module = HitColorModule.instance();
        if (module != null && module.isEnabled() && state.hasRedOverlay) {
            callbackInfo.setReturnValue(OverlayTexture.NO_OVERLAY);
        }
    }
}
