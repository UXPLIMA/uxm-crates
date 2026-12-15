package com.uxplima.crates.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permissible;

import com.uxplima.crates.application.port.Permissions;

public final class BukkitPermissions implements Permissions {

    private final Server server;

    public BukkitPermissions(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public boolean has(UUID player, String node) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(node, "node");
        Player online = server.getPlayer(player);
        if (online != null) {
            return has(online, node);
        }
        OfflinePlayer offline = server.getOfflinePlayer(player);
        return offline.getPlayer() != null && has(offline.getPlayer(), node);
    }

    private static boolean has(Permissible permissible, String node) {
        return permissible.hasPermission(node);
    }
}
