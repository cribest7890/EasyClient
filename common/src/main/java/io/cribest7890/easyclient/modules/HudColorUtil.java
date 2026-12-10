package io.cribest7890.easyclient.modules;

import net.minecraft.util.Mth;

final class HudColorUtil {
    private HudColorUtil() {
    }

    static int chroma(long offset) {
        float hue = ((System.currentTimeMillis() + offset) % 4000L) / 4000.0F;
        return Mth.hsvToArgb(hue, 0.72F, 1.0F, 255);
    }
}
