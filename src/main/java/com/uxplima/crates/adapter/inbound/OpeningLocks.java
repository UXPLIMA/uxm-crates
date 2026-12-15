package com.uxplima.crates.adapter.inbound;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class OpeningLocks implements Listener {

    private final Set<UUID> opening = ConcurrentHashMap.newKeySet();

    public boolean begin(UUID player) {
        return opening.add(Objects.requireNonNull(player, "player"));
    }

    public void end(UUID player) {
        opening.remove(Objects.requireNonNull(player, "player"));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        end(event.getPlayer().getUniqueId());
    }
}
