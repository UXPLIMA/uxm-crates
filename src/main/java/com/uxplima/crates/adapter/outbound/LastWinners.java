package com.uxplima.crates.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.crates.domain.CrateId;

public final class LastWinners {

    public record Win(String player, String reward) {

        public Win {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(reward, "reward");
        }
    }

    private final ConcurrentHashMap<CrateId, Win> byCrate = new ConcurrentHashMap<>();

    public void record(CrateId crate, String player, String reward) {
        Objects.requireNonNull(crate, "crate");
        byCrate.put(crate, new Win(player, reward));
    }

    public Optional<Win> of(CrateId crate) {
        Objects.requireNonNull(crate, "crate");
        return Optional.ofNullable(byCrate.get(crate));
    }
}
