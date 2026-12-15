package com.uxplima.crates.domain.reward;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record WinLimit(int amount, Optional<Duration> reset) {

    public WinLimit {
        Objects.requireNonNull(reset, "reset");
        if (amount < 1) {
            throw new IllegalArgumentException("a win limit must be at least 1, got: " + amount);
        }
        if (reset.isPresent() && (reset.get().isNegative() || reset.get().isZero())) {
            throw new IllegalArgumentException("a win limit reset must be positive, got: " + reset.get());
        }
    }

    public static WinLimit of(int amount) {
        return new WinLimit(amount, Optional.empty());
    }

    public boolean reached(int won) {
        return won >= amount;
    }
}
