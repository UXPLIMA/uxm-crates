package com.uxplima.crates.domain.draw;

import java.util.Objects;

import com.uxplima.crates.domain.RewardId;

public record Odds(RewardId reward, double weight, double chance) {

    public Odds {
        Objects.requireNonNull(reward, "reward");
        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException("a weight is a finite number of zero or more, got: " + weight);
        }
        if (!Double.isFinite(chance) || chance < 0 || chance > 1) {
            throw new IllegalArgumentException("a chance is a fraction between zero and one, got: " + chance);
        }
    }

    public boolean winnable() {
        return chance > 0;
    }
}
