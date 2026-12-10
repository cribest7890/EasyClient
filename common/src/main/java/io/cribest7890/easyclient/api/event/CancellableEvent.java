package io.cribest7890.easyclient.api.event;

public class CancellableEvent {
    private boolean cancelled;

    public final void cancel() {
        cancelled = true;
    }

    public final void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public final boolean isCancelled() {
        return cancelled;
    }
}
