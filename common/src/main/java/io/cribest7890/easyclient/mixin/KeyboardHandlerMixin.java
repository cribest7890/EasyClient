package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.EasyClientCore;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void easyclient$onKeyPress(long window, int action, KeyEvent event, CallbackInfo callbackInfo) {
        KeyInputEvent keyInputEvent = new KeyInputEvent(
                event.key(),
                event.keycode(),
                action,
                event.modifiers()
        );
        EasyClientCore.post(keyInputEvent);

        if (keyInputEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }
}
