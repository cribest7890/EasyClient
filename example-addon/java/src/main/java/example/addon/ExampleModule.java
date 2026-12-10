package example.addon;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import net.minecraft.client.Minecraft;

public final class ExampleModule extends EasyModule {
    private final BooleanSetting showStatus;

    public ExampleModule() {
        super("example_java", "Example Java Module", "A working external Java module", ModuleCategory.UTILITY);
        this.showStatus = addSetting(new BooleanSetting("showStatus", "Show a small status line", true));
    }

    @Override
    public void onClientTick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        if (minecraft.player != null && minecraft.player.tickCount % 200 == 0) {
            minecraft.player.sendOverlayMessage(
                    net.minecraft.network.chat.Component.literal("Example Java module is active")
            );
        }
    }

    @Override
    public void onHudRender(HudRenderEvent event) {
        if (!showStatus.get()) {
            return;
        }

        event.graphics().text(event.font(), "Example Java module", 6, 6, 0xFFFFFFFF);
    }
}
