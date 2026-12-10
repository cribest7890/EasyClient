package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.api.event.MouseInputEvent;
import io.cribest7890.easyclient.api.event.MouseMoveEvent;
import io.cribest7890.easyclient.api.event.MouseScrollEvent;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    private double xpos;

    @Shadow
    private double ypos;

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void easyclient$onButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo callbackInfo) {
        MouseInputEvent event = new MouseInputEvent(buttonInfo.button(), action, buttonInfo.modifiers());
        EasyClientCore.post(event);

        if (event.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void easyclient$onMove(long window, double x, double y, double deltaX, double deltaY,
                                  CallbackInfo callbackInfo) {
        MouseMoveEvent event = new MouseMoveEvent(x, y, deltaX, deltaY);
        EasyClientCore.post(event);

        if (event.isCancelled()) {
            xpos = x;
            ypos = y;
            accumulatedDX = 0.0D;
            accumulatedDY = 0.0D;
            callbackInfo.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void easyclient$onScroll(long window, double horizontal, double vertical, CallbackInfo callbackInfo) {
        MouseScrollEvent event = new MouseScrollEvent(horizontal, vertical);
        EasyClientCore.post(event);

        if (event.isCancelled()) {
            callbackInfo.cancel();
        }
    }
}
