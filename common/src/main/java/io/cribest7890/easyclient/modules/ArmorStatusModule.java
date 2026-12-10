package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ArmorStatusModule extends HudModule {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private final BooleanSetting showDurability;
    private final BooleanSetting showPercentage;
    private final BooleanSetting showIcons;
    private final ColorSetting textColor;

    public ArmorStatusModule() {
        super("armorstatus", "Armor Status", "Shows equipped armor and durability", 120, 4, 116, 88);
        this.showDurability = addSetting(new BooleanSetting("durability", "Show remaining and maximum durability", true));
        this.showPercentage = addSetting(new BooleanSetting("percentage", "Show durability as a percentage", false));
        this.showIcons = addSetting(new BooleanSetting("icons", "Render the armor item icons", true));
        this.textColor = addSetting(new ColorSetting("textColor", "Armor durability text color", 0xFFF2F3F7));
    }

    @Override
    public void render(HudRenderEvent event) {
        if (event.client().player == null) {
            return;
        }

        LivingEntity player = event.client().player;
        GuiGraphicsExtractor graphics = event.graphics();
        Font font = event.font();
        int x = getX();
        int y = getY();
        int rendered = 0;

        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }

            int rowY = y + rendered * 21;
            if (showIcons.get()) {
                graphics.item(stack, x, rowY);
                graphics.itemDecorations(font, stack, x, rowY);
            }

            String text = stack.getHoverName().getString();
            if (stack.isDamageableItem()) {
                int remaining = stack.getMaxDamage() - stack.getDamageValue();
                if (showPercentage.get()) {
                    int percent = stack.getMaxDamage() <= 0
                            ? 0
                            : Math.round(remaining * 100.0F / stack.getMaxDamage());
                    text += " " + percent + "%";
                } else if (showDurability.get()) {
                    text += " " + remaining + "/" + stack.getMaxDamage();
                }
            }

            int textX = x + (showIcons.get() ? 20 : 2);
            graphics.text(font, text, textX, rowY + 5, textColor.get());
            rendered++;
        }

        if (rendered == 0) {
            graphics.text(font, "No armor", x + 2, y + 2, 0xFF9BA0AE);
        }

        setSize(116, Math.max(18, rendered * 21));
    }
}
