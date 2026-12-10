package io.cribest7890.easyclient.modules.toolkit;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.module.ModuleManager;
import io.cribest7890.easyclient.modules.StreamerModeModule;
import net.minecraft.client.Options;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ClientToolkit {
    private ClientToolkit() {}

    private static ActionTool toggle(String id, String label, String help, Function<Options, OptionInstance<Boolean>> option) {
        return new ActionTool(id, label, help, ModuleCategory.CONTROLS, mc -> {
            var value = option.apply(mc.options);
            value.set(!value.get());
            mc.options.save();
            ActionTool.say(mc, label + ": " + (value.get() ? "on" : "off"));
        });
    }

    private static boolean full(Minecraft mc) {
        for (int i = 0; i < 36; i++) if (mc.player.getInventory().getItem(i).isEmpty()) return false;
        return true;
    }

    private static boolean noArrows(Minecraft mc) {
        if (!mc.player.getMainHandItem().is(Items.BOW) || mc.player.isCreative()) return false;
        return mc.player.getProjectile(mc.player.getMainHandItem()).isEmpty();
    }

    public static List<EasyModule> create() {
        List<EasyModule> tools = new ArrayList<>(40);
        tools.addAll(TravelTools.create());
        tools.addAll(InventoryTools.create());
        tools.addAll(List.of(
            new AlertTool("healthbell", "Low Health Bell", "Health at or below 3 hearts.", mc -> mc.player.isAlive() && mc.player.getHealth() <= 6),
            new AlertTool("sprintfuel", "Sprint Fuel", "Food at or below 6: sprinting may be unavailable.", mc -> !mc.player.isCreative() && mc.player.getFoodData().getFoodLevel() <= 6),
            new AlertTool("diverwarning", "Surface Reminder", "Air below 5 seconds: head for the surface.", mc -> mc.player.getAirSupply() < 100),
            new AlertTool("packfull", "Full Pack Notice", "All 36 inventory slots are occupied.", ClientToolkit::full),
            new AlertTool("arrowcheck", "Quiver Check", "Bow equipped without compatible ammunition.", ClientToolkit::noArrows),
            new AlertTool("freezewatch", "Freeze Warning", "Freezing has begun: leave the powder snow.", mc -> mc.player.getTicksFrozen() > 0),
            new AlertTool("firewatch", "Fire Warning", "You are on fire.", mc -> mc.player.isOnFire()),
            new AlertTool("stormwatch", "Thunder Watch", "A thunderstorm is active.", mc -> mc.level.isThundering()),
            new AlertTool("heightwatch", "Build Ceiling", "Within 4 blocks of the build ceiling.", mc -> mc.player.getBlockY() >= mc.level.getMaxY() - 3),
            new AlertTool("voidwatch", "Void Warning", "Below the dimension's minimum build height.", mc -> mc.player.getY() < mc.level.getMinY())
        ));
        tools.addAll(List.of(
            toggle("captionkey", "Subtitle Switch", "Toggle directional sound captions", Options::showSubtitles),
            toggle("outlinekey", "Outline Switch", "Toggle high-contrast block outlines", Options::highContrastBlockOutline),
            toggle("bobbingkey", "View Bob Switch", "Toggle walking camera bob", Options::bobView),
            toggle("flashkey", "Lightning Dimmer", "Toggle lightning flash suppression", Options::hideLightningFlash),
            toggle("crouchkey", "Crouch Mode", "Switch crouch between hold and toggle", Options::toggleCrouch),
            toggle("stepkey", "Auto Step Switch", "Toggle vanilla auto-jump", Options::autoJump),
            toggle("wheelkey", "Wheel Steps", "Toggle discrete scroll-wheel input", Options::discreteMouseScroll),
            toggle("cartcamkey", "Minecart Camera", "Toggle rotation with moving minecarts", Options::rotateWithMinecart),
            toggle("chatdraftkey", "Chat Draft Switch", "Toggle retaining unfinished chat messages", Options::saveChatDrafts),
            toggle("shadowkey", "Shadow Switch", "Toggle entity shadows while playing", Options::entityShadows)
        ));
        return List.copyOf(tools);
    }

    public static void registerAll(ModuleManager manager) {
        create().forEach(manager::register);
        StreamerModeModule.register(manager);
    }
}
