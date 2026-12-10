package io.cribest7890.easyclient.mixin;

import io.cribest7890.easyclient.cape.CapeManager;
import io.cribest7890.easyclient.modules.CapeModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL")
    )
    private void easyclient$applyCape(Avatar avatar, AvatarRenderState state, float partialTick,
                                      CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || avatar != minecraft.player) {
            return;
        }

        CapeModule module = CapeModule.instance();
        if (module == null || !module.isEnabled()) {
            return;
        }

        PlayerSkin skin = state.skin;
        if (skin == null) {
            return;
        }

        if (module.keepVanilla() && skin.cape() != null) {
            return;
        }

        Identifier capeTexture = CapeManager.get().selectedTexture();
        if (capeTexture == null) {
            return;
        }

        state.skin = new PlayerSkin(
                skin.body(),
                // This ID already points to an uploaded texture, not a resource-pack asset.
                new ClientAsset.ResourceTexture(capeTexture, capeTexture),
                skin.elytra(),
                skin.model(),
                skin.secure()
        );
        state.showCape = true;
    }
}
