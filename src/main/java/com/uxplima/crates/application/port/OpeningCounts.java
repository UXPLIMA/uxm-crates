package com.uxplima.crates.application.port;

import java.util.Map;
import java.util.UUID;

import com.uxplima.crates.domain.CrateId;

public interface OpeningCounts {

    long count(UUID player, CrateId crate);

    long total(UUID player);

    Map<CrateId, Long> all(UUID player);

    long increase(UUID player, CrateId crate, int by);
}
