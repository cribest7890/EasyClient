package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class AutoToolModule extends EasyModule {
    private final BooleanSetting switchBack;

    private int originalSlot = -1;
    private int autoSlot = -1;

    public AutoToolModule() {
        super("autotool", "Auto Tool", "Selects the fastest hotbar tool for the block being mined",
                ModuleCategory.UTILITY);
        this.switchBack = addSetting(new BooleanSetting(
                "switchBack",
                "Return to the previous slot when mining stops",
                true
        ));
    }

    @Override
    public void onClientTick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        if (minecraft.player == null || minecraft.level == null || minecraft.hitResult == null
                || (minecraft.gui != null && minecraft.gui.screen() != null)) {
            restore(minecraft);
            return;
        }

        boolean mining = minecraft.options.keyAttack.isDown()
                && minecraft.hitResult.getType() == HitResult.Type.BLOCK;
        if (!mining) {
            restore(minecraft);
            return;
        }

        BlockHitResult hit = (BlockHitResult) minecraft.hitResult;
        BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
        Inventory inventory = minecraft.player.getInventory();
        int current = inventory.getSelectedSlot();
        int best = current;
        float bestScore = score(inventory.getItem(current), state);

        for (int slot = 0; slot < 9; slot++) {
            float candidate = score(inventory.getItem(slot), state);
            if (candidate > bestScore + 0.01F) {
                bestScore = candidate;
                best = slot;
            }
        }

        if (best == current) {
            return;
        }

        if (originalSlot < 0) {
            originalSlot = current;
        }
        inventory.setSelectedSlot(best);
        autoSlot = best;
    }

    @Override
    protected void onDisable() {
        restore(Minecraft.getInstance());
    }

    private float score(ItemStack stack, BlockState state) {
        float speed = stack.getDestroySpeed(state);
        if (stack.isCorrectToolForDrops(state)) {
            speed += 1000.0F;
        }
        return speed;
    }

    private void restore(Minecraft minecraft) {
        if (originalSlot < 0) {
            return;
        }

        if (switchBack.get() && minecraft.player != null && autoSlot >= 0
                && minecraft.player.getInventory().getSelectedSlot() == autoSlot) {
            minecraft.player.getInventory().setSelectedSlot(originalSlot);
        }

        originalSlot = -1;
        autoSlot = -1;
    }
}
