package com.uxplima.crates.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.crates.application.port.Permissions;
import com.uxplima.crates.application.port.WinCounts;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.draw.Eligibility;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardLimits;
import com.uxplima.crates.domain.reward.RewardTable;
import com.uxplima.crates.domain.reward.WinLimit;

public final class RewardEligibility {

    private final WinCounts wins;
    private final Permissions permissions;
    private final Clock clock;

    private final java.util.function.ToDoubleFunction<UUID> luck;

    public RewardEligibility(WinCounts wins, Permissions permissions, Clock clock) {
        this(wins, permissions, clock, player -> 1);
    }

    public RewardEligibility(
            WinCounts wins, Permissions permissions, Clock clock, java.util.function.ToDoubleFunction<UUID> luck) {
        this.wins = Objects.requireNonNull(wins, "wins");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.luck = Objects.requireNonNull(luck, "luck");
    }

    public Eligibility of(UUID player, RewardTable table) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(table, "table");
        Instant now = clock.instant();
        Set<RewardId> exhausted = new LinkedHashSet<>();
        for (Reward reward : table.rewards()) {
            if (isExhausted(player, reward, now)) {
                exhausted.add(reward.id());
            }
        }
        Set<RewardId> frozen = Set.copyOf(exhausted);
        return Eligibility.of(node -> permissions.has(player, node), frozen::contains, luck.applyAsDouble(player));
    }

    private boolean isExhausted(UUID player, Reward reward, Instant now) {
        RewardLimits limits = reward.limits();
        if (!limits.isLimited()) {
            return false;
        }
        Optional<WinLimit> perPlayer = limits.perPlayer();
        if (perPlayer.isPresent()
                && reached(
                        perPlayer.get(),
                        wins.playerWins(player, reward.id()),
                        wins.playerCountedSince(player, reward.id()),
                        now)) {
            return true;
        }
        Optional<WinLimit> global = limits.global();
        return global.isPresent()
                && reached(global.get(), wins.globalWins(reward.id()), wins.globalCountedSince(reward.id()), now);
    }

    private static boolean reached(WinLimit limit, int won, Instant countedSince, Instant now) {
        Optional<Duration> reset = limit.reset();
        if (reset.isPresent() && !now.isBefore(countedSince.plus(reset.get()))) {
            return false;
        }
        return limit.reached(won);
    }
}
