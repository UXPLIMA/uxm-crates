package com.uxplima.crates.domain.log;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.RewardId;

public record OpeningRecord(UUID player, CrateId crate, RewardId reward, double chance, Instant at) {

    public OpeningRecord {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(at, "at");
        if (!Double.isFinite(chance) || chance < 0 || chance > 1) {
            throw new IllegalArgumentException("a chance is a fraction between zero and one, got: " + chance);
        }
    }
}
