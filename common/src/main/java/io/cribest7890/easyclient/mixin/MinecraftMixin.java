package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.EasyClientCore;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void easyclient$onClientTick(CallbackInfo callbackInfo) {
        EasyClientCore.post(new ClientTickEvent((Minecraft) (Object) this));
    }
}
