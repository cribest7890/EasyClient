package io.cribest7890.easyclient.api.event;

import net.minecraft.network.chat.Component;

import java.util.Objects;

public final class ChatReceiveEvent extends CancellableEvent {
    private final Component message;
    private final boolean overlay;

    public ChatReceiveEvent(Component message, boolean overlay) {
        this.message = Objects.requireNonNull(message, "message");
        this.overlay = overlay;
    }

    public Component message() {
        return message;
    }

    public boolean overlay() {
        return overlay;
    }
}
