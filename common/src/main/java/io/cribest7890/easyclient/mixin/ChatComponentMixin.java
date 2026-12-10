package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.api.event.ChatReceiveEvent;
import io.cribest7890.easyclient.EasyClientCore;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Inject(method = "addServerSystemMessage", at = @At("HEAD"), cancellable = true)
    private void easyclient$onServerChat(Component message, CallbackInfo callbackInfo) {
        ChatReceiveEvent event = new ChatReceiveEvent(message, false);
        EasyClientCore.post(event);

        if (event.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "addPlayerMessage", at = @At("HEAD"), cancellable = true)
    private void easyclient$onPlayerChat(
            Component message,
            MessageSignature signature,
            GuiMessageTag tag,
            CallbackInfo callbackInfo
    ) {
        ChatReceiveEvent event = new ChatReceiveEvent(message, false);
        EasyClientCore.post(event);

        if (event.isCancelled()) {
            callbackInfo.cancel();
        }
    }
}
