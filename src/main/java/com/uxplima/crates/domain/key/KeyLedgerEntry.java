package com.uxplima.crates.domain.key;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.domain.KeyId;

public record KeyLedgerEntry(UUID player, KeyId key, int amount, KeyMovement movement, String source, Instant at) {

    public KeyLedgerEntry {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(movement, "movement");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(at, "at");
    }
}
