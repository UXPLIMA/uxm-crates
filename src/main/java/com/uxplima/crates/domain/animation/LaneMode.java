package com.uxplima.crates.domain.animation;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum LaneMode {
    SCROLL,

    EACH,

    SAME,

    RANDOM;

    public static Optional<LaneMode> named(String name) {
        Objects.requireNonNull(name, "name");
        String key = name.trim().toUpperCase(Locale.ROOT);
        for (LaneMode mode : values()) {
            if (mode.name().equals(key)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
