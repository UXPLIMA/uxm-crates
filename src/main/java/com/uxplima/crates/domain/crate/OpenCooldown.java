package com.uxplima.crates.domain.crate;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record OpenCooldown(long seconds) {

    public static final long ONCE_ONLY = -1;

    public OpenCooldown {
        if (seconds < ONCE_ONLY) {
            throw new IllegalArgumentException(
                    "a cooldown is -1 for once only, 0 for none, or a count of seconds, got: " + seconds);
        }
    }

    public static OpenCooldown none() {
        return new OpenCooldown(0);
    }

    public static OpenCooldown onceOnly() {
        return new OpenCooldown(ONCE_ONLY);
    }

    public boolean isOnceOnly() {
        return seconds == ONCE_ONLY;
    }

    public boolean isDisabled() {
        return seconds == 0;
    }

    public Optional<Duration> waiting() {
        return seconds > 0 ? Optional.of(Duration.ofSeconds(seconds)) : Optional.empty();
    }

    public Optional<Instant> nextOpeningAfter(Instant lastOpening) {
        Objects.requireNonNull(lastOpening, "lastOpening");
        if (isDisabled()) {
            return Optional.empty();
        }
        if (isOnceOnly()) {
            return Optional.of(Instant.MAX);
        }
        return Optional.of(lastOpening.plusSeconds(seconds));
    }
}
