package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.modules.FreelookModule;
import io.cribest7890.easyclient.modules.SmoothZoomModule;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void easyclient$applySmoothZoom(CallbackInfoReturnable<Float> callbackInfo) {
        SmoothZoomModule module = SmoothZoomModule.instance();
        if (module != null && module.isEnabled() && module.isZooming()) {
            callbackInfo.setReturnValue(callbackInfo.getReturnValueF() / module.currentZoom());
        }
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void easyclient$applyFreelook(float partialTick, CallbackInfo callbackInfo) {
        FreelookModule module = FreelookModule.instance();
        if (module == null || !module.isEnabled() || !module.isActive()) {
            return;
        }

        Camera camera = (Camera) (Object) this;
        float yaw = camera.yRot() + module.yawOffset();
        float pitch = Mth.clamp(camera.xRot() + module.pitchOffset(), -90.0F, 90.0F);
        setRotation(yaw, pitch);
    }
}
