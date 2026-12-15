package com.uxplima.crates.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class PlayerPositions implements Listener {

    public record Standing(Player player, String world, int x, int y, int z) {

        public Standing {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(world, "world");
        }

        public double distanceTo(Location where) {
            double dx = x + 0.5 - where.getX();
            double dy = y - where.getY();
            double dz = z + 0.5 - where.getZ();
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    private final Map<UUID, Standing> standing = new ConcurrentHashMap<>();

    public List<Standing> everybody() {
        return List.copyOf(new ArrayList<>(standing.values()));
    }

    public java.util.Optional<Standing> of(UUID player) {
        Objects.requireNonNull(player, "player");
        return java.util.Optional.ofNullable(standing.get(player));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }
        remember(event.getPlayer(), to);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Location at = Objects.requireNonNull(event.getPlayer().getLocation(), "location");
        remember(event.getPlayer(), at);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        remember(event.getPlayer(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        remember(event.getPlayer(), event.getRespawnLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        standing.remove(event.getPlayer().getUniqueId());
    }

    private void remember(Player player, Location at) {
        String world = at.getWorld() == null ? "" : at.getWorld().getName();
        standing.put(player.getUniqueId(), new Standing(player, world, at.getBlockX(), at.getBlockY(), at.getBlockZ()));
    }
}
