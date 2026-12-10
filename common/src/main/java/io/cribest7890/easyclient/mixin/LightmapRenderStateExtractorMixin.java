package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.modules.FullbrightModule;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {
    private static final Vector3f EASYCLIENT_WHITE = new Vector3f(1.0F, 1.0F, 1.0F);

    @Inject(method = "extract", at = @At("RETURN"))
    private void easyclient$applyFullbright(LightmapRenderState state, float partialTick, CallbackInfo callbackInfo) {
        FullbrightModule module = FullbrightModule.instance();
        if (module == null || !module.isEnabled()) {
            return;
        }

        state.blockFactor = 1.0F;
        state.skyFactor = 1.0F;
        state.brightness = 1.0F;
        state.blockLightTint = EASYCLIENT_WHITE;
        state.skyLightColor = EASYCLIENT_WHITE;
        state.ambientColor = EASYCLIENT_WHITE;
        state.nightVisionEffectIntensity = 0.0F;
        state.darknessEffectScale = 0.0F;
        state.bossOverlayWorldDarkening = 0.0F;
        state.needsUpdate = true;
    }
}
