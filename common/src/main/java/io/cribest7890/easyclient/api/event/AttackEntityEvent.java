package io.cribest7890.easyclient.api.event;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Objects;

public final class AttackEntityEvent extends CancellableEvent {
    private final Player player;
    private final Entity target;

    public AttackEntityEvent(Player player, Entity target) {
        this.player = Objects.requireNonNull(player, "player");
        this.target = Objects.requireNonNull(target, "target");
    }

    public Player player() {
        return player;
    }

    public Entity target() {
        return target;
    }
}
