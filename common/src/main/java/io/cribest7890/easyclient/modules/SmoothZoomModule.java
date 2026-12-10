package io.cribest7890.easyclient.modules;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.event.MouseScrollEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import io.cribest7890.easyclient.api.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public final class SmoothZoomModule extends EasyModule {
    private static SmoothZoomModule instance;

    private final KeybindSetting zoomKey;
    private final NumberSetting zoomAmount;
    private final NumberSetting smoothness;
    private final BooleanSetting scrollAdjust;

    private boolean held;
    private float currentZoom = 1.0F;
    private float targetZoom = 1.0F;

    public SmoothZoomModule() {
        super("smoothzoom", "Smooth Zoom", "Hold a key to smoothly zoom the camera", ModuleCategory.RENDER);
        this.zoomKey = addSetting(new KeybindSetting("zoomKey", "Key held to zoom", InputConstants.KEY_C));
        this.zoomAmount = addSetting(new NumberSetting("zoom", "Zoom multiplier", 4.0D, 1.5D, 15.0D, 0.1D));
        this.smoothness = addSetting(new NumberSetting("smoothness", "Zoom transition speed", 0.35D, 0.05D, 0.95D, 0.05D));
        this.scrollAdjust = addSetting(new BooleanSetting("scrollAdjust", "Adjust zoom with the scroll wheel", true));
        instance = this;
    }

    public static SmoothZoomModule instance() {
        return instance;
    }

    public float currentZoom() {
        return currentZoom;
    }

    public boolean isZooming() {
        return currentZoom > 1.001F;
    }

    @Override
    public void onKeyInput(KeyInputEvent event) {
        if (event.key() != zoomKey.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui != null && minecraft.gui.screen() != null) {
            return;
        }

        if (event.isPressed()) {
            held = true;
            targetZoom = zoomAmount.getFloat();
        } else if (event.isReleased()) {
            held = false;
            targetZoom = 1.0F;
        }
    }

    @Override
    public void onMouseScroll(MouseScrollEvent event) {
        if (!held || !scrollAdjust.get()) {
            return;
        }

        zoomAmount.set(zoomAmount.get() + event.vertical() * 0.5D);
        targetZoom = zoomAmount.getFloat();
        event.cancel();
    }

    @Override
    public void onClientTick(ClientTickEvent event) {
        targetZoom = held ? zoomAmount.getFloat() : 1.0F;
        float amount = smoothness.getFloat();
        currentZoom += (targetZoom - currentZoom) * amount;
        if (Math.abs(targetZoom - currentZoom) < 0.001F) {
            currentZoom = targetZoom;
        }
    }

    @Override
    protected void onDisable() {
        held = false;
        currentZoom = 1.0F;
        targetZoom = 1.0F;
    }
}
