package io.cribest7890.easyclient.api.event;

public final class MouseScrollEvent extends CancellableEvent {
    private final double horizontal;
    private final double vertical;

    public MouseScrollEvent(double horizontal, double vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
    }

    public double horizontal() {
        return horizontal;
    }

    public double vertical() {
        return vertical;
    }
}
