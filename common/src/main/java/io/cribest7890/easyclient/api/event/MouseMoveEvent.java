package io.cribest7890.easyclient.api.event;

public final class MouseMoveEvent extends CancellableEvent {
    private final double xpos;
    private final double ypos;
    private final double deltaX;
    private final double deltaY;

    public MouseMoveEvent(double xpos, double ypos, double deltaX, double deltaY) {
        this.xpos = xpos;
        this.ypos = ypos;
        this.deltaX = deltaX;
        this.deltaY = deltaY;
    }

    public double xpos() {
        return xpos;
    }

    public double ypos() {
        return ypos;
    }

    public double deltaX() {
        return deltaX;
    }

    public double deltaY() {
        return deltaY;
    }
}
