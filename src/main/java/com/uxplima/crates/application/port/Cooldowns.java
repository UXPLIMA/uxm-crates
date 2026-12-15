package com.uxplima.crates.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.domain.CrateId;

public interface Cooldowns {

    Optional<Instant> lastOpening(UUID player, CrateId crate);

    java.util.Map<CrateId, Instant> lastOpenings(UUID player);

    void record(UUID player, CrateId crate, Instant at);

    void clear(UUID player, CrateId crate);
}
