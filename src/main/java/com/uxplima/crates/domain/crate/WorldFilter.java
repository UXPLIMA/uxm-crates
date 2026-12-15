package com.uxplima.crates.domain.crate;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record WorldFilter(Mode mode, List<String> worlds) {

    public enum Mode {
        BLACKLIST,

        WHITELIST
    }

    public WorldFilter {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(worlds, "worlds");
        worlds = worlds.stream().map(name -> name.toLowerCase(Locale.ROOT)).toList();
    }

    public static WorldFilter everywhere() {
        return new WorldFilter(Mode.BLACKLIST, List.of());
    }

    public boolean allows(String world) {
        Objects.requireNonNull(world, "world");
        if (worlds.isEmpty()) {
            return true;
        }
        boolean named = worlds.contains(world.toLowerCase(Locale.ROOT));
        return mode == Mode.WHITELIST ? named : !named;
    }
}
