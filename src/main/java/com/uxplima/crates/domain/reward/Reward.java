package com.uxplima.crates.domain.reward;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.RewardId;

public record Reward(
        RewardId id,
        double weight,
        RewardDisplay display,
        RewardGrant grant,
        RewardLimits limits,
        Optional<String> permission,
        Optional<Guarantee> guarantee,
        List<RewardId> linked,
        boolean linkTarget,
        boolean fallback,
        boolean announce,
        boolean luck) {

    public Reward {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(grant, "grant");
        Objects.requireNonNull(limits, "limits");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(guarantee, "guarantee");
        Objects.requireNonNull(linked, "linked");
        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException("a weight is a finite number of zero or more, got: " + weight);
        }
        if (permission.isPresent() && permission.get().isBlank()) {
            throw new IllegalArgumentException("a reward permission must not be blank");
        }
        linked = List.copyOf(linked);
        if (linked.contains(id)) {
            throw new IllegalArgumentException("a reward cannot link to itself: " + id);
        }
    }

    public Reward(
            RewardId id,
            double weight,
            RewardDisplay display,
            RewardGrant grant,
            RewardLimits limits,
            Optional<String> permission,
            Optional<Guarantee> guarantee,
            List<RewardId> linked,
            boolean linkTarget,
            boolean fallback,
            boolean announce) {
        this(id, weight, display, grant, limits, permission, guarantee, linked, linkTarget, fallback, announce, true);
    }

    public static Reward of(RewardId id, double weight) {
        return new Reward(
                id,
                weight,
                RewardDisplay.named(id.value()),
                RewardGrant.nothing(),
                RewardLimits.none(),
                Optional.empty(),
                Optional.empty(),
                List.of(),
                false,
                false,
                false);
    }
}
