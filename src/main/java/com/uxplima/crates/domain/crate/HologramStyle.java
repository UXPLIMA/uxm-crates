package com.uxplima.crates.domain.crate;

import java.util.Objects;
import java.util.Optional;

public record HologramStyle(double height, double viewDistance, int refreshMillis, Optional<String> appearance) {

    public static final double DEFAULT_HEIGHT = 1.6;

    public static final double DEFAULT_VIEW_DISTANCE = 32.0;

    public static final int DEFAULT_REFRESH_MILLIS = 500;

    private static final HologramStyle PLAIN =
            new HologramStyle(DEFAULT_HEIGHT, DEFAULT_VIEW_DISTANCE, DEFAULT_REFRESH_MILLIS, Optional.empty());

    public HologramStyle {
        Objects.requireNonNull(appearance, "appearance");
        if (viewDistance <= 0) {
            throw new IllegalArgumentException("a view distance is greater than zero, and this one is " + viewDistance);
        }
        if (refreshMillis < 1) {
            throw new IllegalArgumentException("a refresh is at least a millisecond, and this one is " + refreshMillis);
        }
    }

    public static HologramStyle plain() {
        return PLAIN;
    }
}
