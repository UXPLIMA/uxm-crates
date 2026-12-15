package com.uxplima.crates.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.crates.application.port.MilestoneClaims;
import com.uxplima.crates.application.port.OpeningCounts;
import com.uxplima.crates.domain.milestone.Milestone;
import com.uxplima.crates.domain.milestone.MilestoneScope;

public final class ReadMilestones {

    public record Progress(Milestone milestone, long openings, boolean reached, boolean claimed) {

        public Progress {
            Objects.requireNonNull(milestone, "milestone");
        }

        public boolean claimable() {
            return reached && !claimed;
        }

        public long remaining() {
            return Math.max(0, milestone.openings() - openings);
        }
    }

    private final OpeningCounts counts;
    private final MilestoneClaims claims;

    public ReadMilestones(OpeningCounts counts, MilestoneClaims claims) {
        this.counts = Objects.requireNonNull(counts, "counts");
        this.claims = Objects.requireNonNull(claims, "claims");
    }

    public List<Progress> of(UUID player, MilestoneScope scope, List<Milestone> milestones) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(milestones, "milestones");
        long openings = openingsOf(player, scope);
        Set<Integer> taken = claims.claimedOf(player, scope);
        List<Progress> progress = new ArrayList<>(milestones.size());
        for (Milestone milestone : milestones) {
            progress.add(new Progress(
                    milestone, openings, milestone.reachedAt(openings), taken.contains(milestone.openings())));
        }
        return List.copyOf(progress);
    }

    public Optional<Progress> next(UUID player, MilestoneScope scope, List<Milestone> milestones) {
        for (Progress progress : of(player, scope, milestones)) {
            if (!progress.reached()) {
                return Optional.of(progress);
            }
        }
        return Optional.empty();
    }

    public boolean take(UUID player, MilestoneScope scope, Milestone milestone) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(milestone, "milestone");
        if (!milestone.reachedAt(openingsOf(player, scope))) {
            return false;
        }
        return claims.claim(player, scope, milestone.openings());
    }

    private long openingsOf(UUID player, MilestoneScope scope) {
        return scope.crate().map(crate -> counts.count(player, crate)).orElseGet(() -> counts.total(player));
    }
}
