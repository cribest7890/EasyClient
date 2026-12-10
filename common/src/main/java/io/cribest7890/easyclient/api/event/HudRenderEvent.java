package io.cribest7890.easyclient.api.event;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Objects;

public final class HudRenderEvent {
    private final GuiGraphicsExtractor graphics;
    private final DeltaTracker delta;
    private final Minecraft client;

    public HudRenderEvent(GuiGraphicsExtractor graphics, DeltaTracker delta, Minecraft client) {
        this.graphics = Objects.requireNonNull(graphics, "graphics");
        this.delta = Objects.requireNonNull(delta, "delta");
        this.client = Objects.requireNonNull(client, "client");
    }

    public GuiGraphicsExtractor graphics() {
        return graphics;
    }

    public DeltaTracker delta() {
        return delta;
    }

    public Minecraft client() {
        return client;
    }

    public Font font() {
        return client.font;
    }

    public int width() {
        return graphics.guiWidth();
    }

    public int height() {
        return graphics.guiHeight();
    }

    public int mouseX() {
        return (int) client.mouseHandler.getScaledXPos(client.getWindow());
    }

    public int mouseY() {
        return (int) client.mouseHandler.getScaledYPos(client.getWindow());
    }
}
