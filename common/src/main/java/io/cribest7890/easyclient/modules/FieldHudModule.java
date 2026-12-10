package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import io.cribest7890.easyclient.module.ModuleManager;
import net.minecraft.client.player.LocalPlayer;
import java.util.function.Function;

/** Small readouts with independent module switches, positions and colors. */
public final class FieldHudModule extends HudModule {
    private final Function<LocalPlayer, String> readout;
    private final ColorSetting color;

    private FieldHudModule(String id, String name, String description, int y, Function<LocalPlayer, String> readout) {
        super(id, name, description, 128, y, 116, 12);
        this.readout = readout;
        color = addSetting(new ColorSetting("textColor", "Readout color", 0xFFF2F3F7));
    }

    public static void registerAll(ModuleManager modules) {
        modules.register(new FieldHudModule("breath", "Breath Monitor", "Remaining air while diving", 40, p -> {
            int air = p.getAirSupply();
            return air >= p.getMaxAirSupply() ? "" : "Air: " + Math.max(0, (air + 19) / 20) + "s";
        }));
        modules.register(new FieldHudModule("toollife", "Tool Life", "Uses remaining on your held tool", 56, p -> {
            var stack = p.getMainHandItem();
            return stack.isDamageableItem() ? "Durability: " + (stack.getMaxDamage() - stack.getDamageValue()) + "/" + stack.getMaxDamage() : "";
        }));
        modules.register(new FieldHudModule("packspace", "Pack Space", "Empty slots in your hotbar and backpack", 72, p -> {
            int free = 0;
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) free++;
            return "Free slots: " + free + "/36";
        }));
        modules.register(new FieldHudModule("chunklocal", "Chunk Position", "Chunk coordinates and position within the chunk", 88, p -> {
            if (StreamerModeModule.active()) return "";
            var pos = p.blockPosition();
            int x = pos.getX(), z = pos.getZ();
            return "Chunk: " + Math.floorDiv(x, 16) + ", " + Math.floorDiv(z, 16) + " | Local: " + Math.floorMod(x, 16) + ", " + Math.floorMod(z, 16);
        }));
        modules.register(new FieldHudModule("xpnext", "Next Level", "XP still needed for the next level", 104, p -> {
            int cost = p.getXpNeededForNextLevel();
            return "Level " + p.experienceLevel + " | " + Math.max(0, cost - Math.round(p.experienceProgress * cost)) + " XP to go";
        }));
    }

    @Override public void render(HudRenderEvent event) {
        LocalPlayer player = event.client().player;
        if (player == null) return;
        String text = readout.apply(player);
        if (text.isEmpty()) return;
        setSize(event.font().width(text) + 4, event.font().lineHeight + 2);
        event.graphics().text(event.font(), text, getX() + 2, getY() + 1, color.get());
    }
}
