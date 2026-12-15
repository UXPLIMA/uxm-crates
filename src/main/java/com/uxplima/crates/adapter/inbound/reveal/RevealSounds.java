package com.uxplima.crates.adapter.inbound.reveal;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmlib.common.Sounds;

final class RevealSounds {

    private RevealSounds() {}

    static void play(Server server, String name, Set<UUID> audience, Location at) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(audience, "audience");
        Objects.requireNonNull(at, "at");
        if (name.isBlank()) {
            return;
        }
        Sounds.resolve(name).ifPresent(sound -> {
            for (UUID id : audience) {
                Player listener = server.getPlayer(id);
                if (listener != null) {
                    listener.playSound(at, sound, 1f, 1f);
                }
            }
        });
    }
}
