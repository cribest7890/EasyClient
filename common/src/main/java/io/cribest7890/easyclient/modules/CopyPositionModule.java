package io.cribest7890.easyclient.modules;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class CopyPositionModule extends EasyModule {
    private final KeybindSetting key = addSetting(new KeybindSetting("copyKey", "Copy coordinates", InputConstants.KEY_F9));
    private final BooleanSetting target = addSetting(new BooleanSetting("targetBlock", "Copy the aimed-at block instead", false));

    public CopyPositionModule() {
        super("copyposition", "Copy Position", "Copy block coordinates without opening chat", ModuleCategory.UTILITY);
    }

    @Override public void onKeyInput(KeyInputEvent event) {
        var mc = Minecraft.getInstance();
        if (!event.isPressed() || event.key() != key.get() || mc.player == null || mc.gui.screen() != null) return;
        var pos = mc.player.blockPosition();
        if (target.get()) {
            if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
                mc.gui.hud.getChat().addClientSystemMessage(Component.literal("Aim at a block to copy its position."));
                return;
            }
            pos = hit.getBlockPos();
        }
        String text = pos.getX() + " " + pos.getY() + " " + pos.getZ();
        mc.keyboardHandler.setClipboard(text);
        mc.gui.hud.getChat().addClientSystemMessage(Component.literal("Copied: " + text));
    }
}
