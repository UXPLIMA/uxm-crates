package com.uxplima.crates.domain.reward;

import java.util.Objects;
import java.util.Optional;

public record RewardLimits(Optional<WinLimit> perPlayer, Optional<WinLimit> global) {

    public RewardLimits {
        Objects.requireNonNull(perPlayer, "perPlayer");
        Objects.requireNonNull(global, "global");
    }

    public static RewardLimits none() {
        return new RewardLimits(Optional.empty(), Optional.empty());
    }

    public boolean isLimited() {
        return perPlayer.isPresent() || global.isPresent();
    }
}
