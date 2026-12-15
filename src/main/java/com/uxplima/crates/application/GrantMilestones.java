package com.uxplima.crates.application;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.domain.milestone.Milestone;
import com.uxplima.crates.domain.milestone.MilestoneScope;
import com.uxplima.crates.domain.reward.PendingReward;

public final class GrantMilestones {

    public record Granted(Milestone milestone, PendingReward row) {

        public Granted {
            Objects.requireNonNull(milestone, "milestone");
            Objects.requireNonNull(row, "row");
        }
    }

    private final ReadMilestones milestones;
    private final PendingRewards pending;
    private final Clock clock;

    public GrantMilestones(ReadMilestones milestones, PendingRewards pending, Clock clock) {
        this.milestones = Objects.requireNonNull(milestones, "milestones");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public List<Granted> automatic(UUID player, MilestoneScope scope, List<Milestone> ladder) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(ladder, "ladder");
        List<Granted> given = new ArrayList<>();
        for (ReadMilestones.Progress progress : milestones.of(player, scope, ladder)) {
            if (!progress.claimable() || !progress.milestone().automatic()) {
                continue;
            }
            Milestone milestone = progress.milestone();
            take(player, scope, milestone).ifPresent(row -> given.add(new Granted(milestone, row)));
        }
        return List.copyOf(given);
    }

    public Optional<PendingReward> take(UUID player, MilestoneScope scope, Milestone milestone) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(milestone, "milestone");
        if (!milestones.take(player, scope, milestone)) {
            return Optional.empty();
        }
        return Optional.of(pending.add(new PendingReward(
                PendingReward.UNSAVED,
                player,
                scope.crate(),
                Optional.empty(),
                milestone.name(),
                milestone.items(),
                milestone.commands(),
                clock.instant())));
    }
}
