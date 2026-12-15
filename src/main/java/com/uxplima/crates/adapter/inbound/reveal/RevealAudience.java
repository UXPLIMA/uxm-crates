package com.uxplima.crates.adapter.inbound.reveal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.inbound.listener.PlayerPositions;
import com.uxplima.crates.domain.crate.Visibility;

public final class RevealAudience {

    private RevealAudience() {}

    public static List<Player> of(Player opener, Location where, Visibility visibility, PlayerPositions positions) {
        Objects.requireNonNull(opener, "opener");
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(positions, "positions");
        List<Player> viewers = new ArrayList<>();
        viewers.add(opener);
        if (visibility instanceof Visibility.OpenerOnly) {
            return List.copyOf(viewers);
        }
        String world = where.getWorld() == null ? "" : where.getWorld().getName();
        for (PlayerPositions.Standing standing : positions.everybody()) {
            if (standing.player().equals(opener) || !standing.world().equals(world)) {
                continue;
            }
            if (visibility.covers(standing.distanceTo(where))) {
                viewers.add(standing.player());
            }
        }
        return List.copyOf(viewers);
    }
}
