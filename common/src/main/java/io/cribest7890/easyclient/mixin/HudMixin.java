package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.EasyClientCore;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void easyclient$onHudRender(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo callbackInfo) {
        if (((Hud) (Object) this).isHidden()) {
            return;
        }

        EasyClientCore.post(new HudRenderEvent(graphics, delta, Minecraft.getInstance()));
    }
}
