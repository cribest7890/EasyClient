package io.cribest7890.easyclient.api.event;

public final class MouseInputEvent extends CancellableEvent {
    private final int button;
    private final int action;
    private final int modifiers;

    public MouseInputEvent(int button, int action, int modifiers) {
        this.button = button;
        this.action = action;
        this.modifiers = modifiers;
    }

    public int button() {
        return button;
    }

    public int action() {
        return action;
    }

    public int modifiers() {
        return modifiers;
    }

    public boolean isPressed() {
        return action == 1;
    }

    public boolean isReleased() {
        return action == 0;
    }
}
