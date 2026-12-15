package com.uxplima.crates.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.crates.application.port.Cooldowns;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.KeyBalances;
import com.uxplima.crates.application.port.OpeningCounts;
import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.application.port.RerollGrants;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.OpenCooldown;

public final class PlayerTotals {

    public record Snapshot(
            Map<KeyId, Integer> keys,
            Map<CrateId, Long> openings,
            Map<CrateId, Duration> cooldowns,
            int pending,
            int rerolls,
            Instant readAt) {

        public Snapshot {
            keys = Map.copyOf(keys);
            openings = Map.copyOf(openings);
            cooldowns = Map.copyOf(cooldowns);
            Objects.requireNonNull(readAt, "readAt");
        }

        public static Snapshot empty() {
            return new Snapshot(Map.of(), Map.of(), Map.of(), 0, 0, Instant.EPOCH);
        }

        public int totalKeys() {
            int total = 0;
            for (int held : keys.values()) {
                total += held;
            }
            return total;
        }

        public Optional<Duration> waitOn(CrateId crate, Instant now) {
            Objects.requireNonNull(crate, "crate");
            Objects.requireNonNull(now, "now");
            Duration waiting = cooldowns.get(crate);
            if (waiting == null) {
                return Optional.empty();
            }
            Duration left = waiting.minus(Duration.between(readAt, now));
            return left.isNegative() || left.isZero() ? Optional.empty() : Optional.of(left);
        }

        public long totalOpenings() {
            long total = 0;
            for (long opened : openings.values()) {
                total += opened;
            }
            return total;
        }
    }

    private final KeyBalances balances;
    private final OpeningCounts counts;
    private final Cooldowns cooldowns;
    private final PendingRewards pending;
    private final RerollGrants rerolls;
    private final CrateCatalog crates;
    private final Clock clock;

    private final ConcurrentHashMap<UUID, Snapshot> byPlayer = new ConcurrentHashMap<>();

    public PlayerTotals(
            KeyBalances balances,
            OpeningCounts counts,
            Cooldowns cooldowns,
            PendingRewards pending,
            RerollGrants rerolls,
            CrateCatalog crates,
            Clock clock) {
        this.balances = Objects.requireNonNull(balances, "balances");
        this.counts = Objects.requireNonNull(counts, "counts");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.rerolls = Objects.requireNonNull(rerolls, "rerolls");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Snapshot of(UUID player) {
        Objects.requireNonNull(player, "player");
        return byPlayer.getOrDefault(player, Snapshot.empty());
    }

    public void refresh(UUID player) {
        Objects.requireNonNull(player, "player");
        Instant now = clock.instant();
        Map<CrateId, Instant> opened = cooldowns.lastOpenings(player);
        Map<CrateId, Duration> waiting = new java.util.LinkedHashMap<>();
        for (Crate crate : crates.all()) {
            waitOf(opened.get(crate.id()), crate, now).ifPresent(left -> waiting.put(crate.id(), left));
        }
        byPlayer.put(
                player,
                new Snapshot(
                        balances.all(player),
                        counts.all(player),
                        waiting,
                        pending.count(player),
                        rerolls.of(player),
                        now));
    }

    public void forget(UUID player) {
        byPlayer.remove(player);
    }

    private static Optional<Duration> waitOf(
            @org.jspecify.annotations.Nullable Instant last, Crate crate, Instant now) {
        OpenCooldown cooldown = crate.cooldown();
        if (cooldown.isDisabled() || last == null) {
            return Optional.empty();
        }
        if (cooldown.isOnceOnly()) {
            return Optional.of(Duration.ofSeconds(Long.MAX_VALUE));
        }
        Duration left = Duration.between(now, last.plusSeconds(cooldown.seconds()));
        return left.isNegative() ? Optional.empty() : Optional.of(left);
    }
}
