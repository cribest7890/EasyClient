package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.api.event.AttackEntityEvent;
import io.cribest7890.easyclient.EasyClientCore;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void easyclient$onAttack(Player player, Entity target, CallbackInfo callbackInfo) {
        AttackEntityEvent event = new AttackEntityEvent(player, target);
        EasyClientCore.post(event);

        if (event.isCancelled()) {
            callbackInfo.cancel();
        }
    }
}
