package io.cribest7890.easyclient.modules;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.event.MouseMoveEvent;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import io.cribest7890.easyclient.api.setting.NumberSetting;

public final class FreelookModule extends EasyModule {
    private static FreelookModule instance;

    private final KeybindSetting freelookKey;
    private final NumberSetting sensitivity;

    private boolean active;
    private float yawOffset;
    private float pitchOffset;

    public FreelookModule() {
        super("freelook", "Freelook", "Hold a key to look around without turning your body", ModuleCategory.RENDER);
        this.freelookKey = addSetting(new KeybindSetting("freelookKey", "Key held to activate freelook", InputConstants.KEY_LALT));
        this.sensitivity = addSetting(new NumberSetting("sensitivity", "Freelook mouse sensitivity", 0.15D, 0.02D, 1.0D, 0.01D));
        instance = this;
    }

    public static FreelookModule instance() {
        return instance;
    }

    public boolean isActive() {
        return active;
    }

    public float yawOffset() {
        return yawOffset;
    }

    public float pitchOffset() {
        return pitchOffset;
    }

    @Override
    public void onKeyInput(KeyInputEvent event) {
        if (event.key() != freelookKey.get()) {
            return;
        }

        if (event.isPressed()) {
            active = true;
        } else if (event.isReleased()) {
            active = false;
            reset();
        }
    }

    @Override
    public void onMouseMove(MouseMoveEvent event) {
        if (!active) {
            return;
        }

        float amount = sensitivity.getFloat();
        yawOffset += (float) event.deltaX() * amount;
        pitchOffset += (float) event.deltaY() * amount;
        pitchOffset = Math.max(-90.0F, Math.min(90.0F, pitchOffset));
        event.cancel();
    }

    @Override
    protected void onDisable() {
        active = false;
        reset();
    }

    private void reset() {
        yawOffset = 0.0F;
        pitchOffset = 0.0F;
    }
}
