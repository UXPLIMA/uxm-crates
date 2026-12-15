package com.uxplima.crates.domain.milestone;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.CrateId;

public record MilestoneScope(Optional<CrateId> crate) {

    public MilestoneScope {
        Objects.requireNonNull(crate, "crate");
    }

    public static MilestoneScope ofCrate(CrateId crate) {
        return new MilestoneScope(Optional.of(Objects.requireNonNull(crate, "crate")));
    }

    public static MilestoneScope everyCrate() {
        return new MilestoneScope(Optional.empty());
    }

    public boolean isEveryCrate() {
        return crate.isEmpty();
    }
}
