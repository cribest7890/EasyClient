package io.cribest7890.easyclient.api;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import net.minecraft.client.Minecraft;

public abstract class HudModule extends EasyModule {
    private int x;
    private int y;
    private int width;
    private int height;

    private boolean dragging;
    private int dragOffsetX;
    private int dragOffsetY;

    protected HudModule(String id, String name, String description, int x, int y, int width, int height) {
        this(id, name, description, x, y, width, height, ModuleCategory.HUD);
    }

    protected HudModule(String id, String name, String description, int x, int y, int width, int height,
                        ModuleCategory category) {
        super(id, name, description, category);
        this.x = x;
        this.y = y;
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    public final int getX() {
        return x;
    }

    public final int getY() {
        return y;
    }

    public final int getWidth() {
        return width;
    }

    public final int getHeight() {
        return height;
    }

    public final void setPosition(int x, int y) {
        if (this.x == x && this.y == y) {
            return;
        }

        this.x = x;
        this.y = y;
        notifyChanged();
    }

    public final void setSize(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    public final Bounds bounds() {
        return new Bounds(x, y, width, height);
    }

    public final boolean mousePressed(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !isEnabled() || !bounds().contains(mouseX, mouseY)) {
            return false;
        }

        dragging = true;
        dragOffsetX = (int) mouseX - x;
        dragOffsetY = (int) mouseY - y;
        return true;
    }

    public final boolean mouseDragged(double mouseX, double mouseY) {
        if (!dragging) {
            return false;
        }

        setPosition((int) mouseX - dragOffsetX, (int) mouseY - dragOffsetY);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getWindow() != null) {
            clampToScreen(minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
        }
        return true;
    }

    public final void mouseReleased() {
        dragging = false;
    }

    public final void clampToScreen(int screenWidth, int screenHeight) {
        int maxX = Math.max(0, screenWidth - width);
        int maxY = Math.max(0, screenHeight - height);
        x = Math.max(0, Math.min(x, maxX));
        y = Math.max(0, Math.min(y, maxY));
    }

    @Override
    public void onHudRender(HudRenderEvent event) {
        if (isEnabled()) {
            render(event);
        }
    }

    public abstract void render(HudRenderEvent event);

    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(double pointX, double pointY) {
            return pointX >= x && pointX < x + width && pointY >= y && pointY < y + height;
        }
    }
}
