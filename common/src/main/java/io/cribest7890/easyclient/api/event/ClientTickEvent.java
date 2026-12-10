package io.cribest7890.easyclient.api.event;

import net.minecraft.client.Minecraft;

import java.util.Objects;

public final class ClientTickEvent {
    private final Minecraft client;

    public ClientTickEvent(Minecraft client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    public Minecraft client() {
        return client;
    }
}
