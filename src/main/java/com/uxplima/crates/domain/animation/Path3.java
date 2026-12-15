package com.uxplima.crates.domain.animation;

import java.util.Objects;
import java.util.Optional;

public record Path3(String x, String y, String z) {

    public Path3 {
        Objects.requireNonNull(x, "x");
        Objects.requireNonNull(y, "y");
        Objects.requireNonNull(z, "z");
    }

    public static Optional<Path3> of(String x, String y, String z) {
        String left = x.strip();
        String up = y.strip();
        String forward = z.strip();
        if (left.isEmpty() && up.isEmpty() && forward.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(
                new Path3(left.isEmpty() ? "0" : left, up.isEmpty() ? "0" : up, forward.isEmpty() ? "0" : forward));
    }
}
