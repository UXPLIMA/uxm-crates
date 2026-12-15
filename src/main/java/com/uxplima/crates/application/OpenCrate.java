package com.uxplima.crates.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.Cooldowns;
import com.uxplima.crates.application.port.CostGateway;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.KeyPayment;
import com.uxplima.crates.application.port.LandAccess;
import com.uxplima.crates.application.port.OpeningCounts;
import com.uxplima.crates.application.port.OpeningLog;
import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.application.port.Permissions;
import com.uxplima.crates.application.port.WinCounts;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.GroupId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.OpenCooldown;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.draw.CrateDraw;
import com.uxplima.crates.domain.draw.DrawRequest;
import com.uxplima.crates.domain.draw.DrawResult;
import com.uxplima.crates.domain.draw.Eligibility;
import com.uxplima.crates.domain.draw.RandomSource;
import com.uxplima.crates.domain.draw.Win;
import com.uxplima.crates.domain.log.OpeningRecord;
import com.uxplima.crates.domain.reward.PendingReward;
import com.uxplima.crates.domain.reward.Reward;

public final class OpenCrate {

    public static final String COOLDOWN_BYPASS = "uxmcrates.cooldown.bypass";

    public enum Refusal {
        UNKNOWN_CRATE,

        NO_PERMISSION,

        REQUIREMENTS,

        PROTECTED_LAND,

        ON_COOLDOWN,

        ONCE_ONLY,

        WRONG_WORLD,

        NO_KEY,

        CANNOT_PAY,

        NOTHING_TO_GIVE
    }

    public record Request(
            UUID player, CrateId crate, Optional<WorldPosition> at, boolean spendKey, boolean respectCooldown) {

        public Request {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(crate, "crate");
            Objects.requireNonNull(at, "at");
        }

        public static Request byCommand(UUID player, CrateId crate) {
            return new Request(player, crate, Optional.empty(), true, true);
        }

        public static Request atBlock(UUID player, CrateId crate, WorldPosition position) {
            return new Request(player, crate, Optional.of(position), true, true);
        }

        public static Request forced(UUID player, CrateId crate) {
            return new Request(player, crate, Optional.empty(), false, false);
        }
    }

    public sealed interface Outcome {

        record Opened(Crate crate, DrawResult result, List<PendingReward> decided, long openingNumber)
                implements Outcome {

            public Opened {
                Objects.requireNonNull(crate, "crate");
                Objects.requireNonNull(result, "result");
                decided = List.copyOf(decided);
            }
        }

        record Choosing(
                UUID player, Crate crate, List<Reward> candidates, long openingNumber, Optional<KeyPayment.Spent> spent)
                implements Outcome {

            public Choosing {
                Objects.requireNonNull(player, "player");
                Objects.requireNonNull(crate, "crate");
                Objects.requireNonNull(spent, "spent");
                candidates = List.copyOf(candidates);
            }
        }

        record Refused(Refusal reason, Optional<Duration> waiting) implements Outcome {

            public Refused {
                Objects.requireNonNull(reason, "reason");
                Objects.requireNonNull(waiting, "waiting");
            }

            public static Refused of(Refusal reason) {
                return new Refused(reason, Optional.empty());
            }
        }
    }

    private final CrateCatalog crates;
    private final RewardEligibility eligibility;
    private final KeyPayment keys;
    private final CostGateway costs;
    private final Cooldowns cooldowns;
    private final OpeningCounts counts;
    private final WinCounts wins;
    private final PendingRewards pending;
    private final OpeningLog log;
    private final Permissions permissions;
    private final LandAccess land;
    private final RandomSource random;
    private final Clock clock;

    public OpenCrate(
            CrateCatalog crates,
            RewardEligibility eligibility,
            KeyPayment keys,
            CostGateway costs,
            Cooldowns cooldowns,
            OpeningCounts counts,
            WinCounts wins,
            PendingRewards pending,
            OpeningLog log,
            Permissions permissions,
            LandAccess land,
            RandomSource random,
            Clock clock) {
        this.crates = Objects.requireNonNull(crates, "crates");
        this.eligibility = Objects.requireNonNull(eligibility, "eligibility");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.costs = Objects.requireNonNull(costs, "costs");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.counts = Objects.requireNonNull(counts, "counts");
        this.wins = Objects.requireNonNull(wins, "wins");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.log = Objects.requireNonNull(log, "log");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.land = Objects.requireNonNull(land, "land");
        this.random = Objects.requireNonNull(random, "random");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Outcome run(Request request) {
        Objects.requireNonNull(request, "request");
        Optional<Crate> found = crates.find(request.crate());
        if (found.isEmpty()) {
            return Outcome.Refused.of(Refusal.UNKNOWN_CRATE);
        }
        Crate crate = found.get();
        Optional<Outcome.Refused> gate = refusedBefore(crate, request);
        if (gate.isPresent()) {
            return gate.get();
        }
        return decideAndTake(crate, request);
    }

    private Optional<Outcome.Refused> refusedBefore(Crate crate, Request request) {
        UUID player = request.player();
        if (crate.permission().isPresent()
                && !permissions.has(player, crate.permission().get())) {
            return Optional.of(Outcome.Refused.of(Refusal.NO_PERMISSION));
        }
        if (!costs.meets(player, crate.requirements())) {
            return Optional.of(Outcome.Refused.of(Refusal.REQUIREMENTS));
        }
        Optional<WorldPosition> at = request.at();
        if (at.isPresent() && !land.mayOpen(player, at.get())) {
            return Optional.of(Outcome.Refused.of(Refusal.PROTECTED_LAND));
        }
        boolean waits = request.respectCooldown() && !permissions.has(player, COOLDOWN_BYPASS);
        return waits ? cooldownRefusal(crate, player) : Optional.empty();
    }

    private Optional<Outcome.Refused> cooldownRefusal(Crate crate, UUID player) {
        OpenCooldown cooldown = crate.cooldown();
        if (cooldown.isDisabled()) {
            return Optional.empty();
        }
        Optional<Instant> last = cooldowns.lastOpening(player, crate.id());
        if (last.isEmpty()) {
            return Optional.empty();
        }
        if (cooldown.isOnceOnly()) {
            return Optional.of(Outcome.Refused.of(Refusal.ONCE_ONLY));
        }
        Instant now = clock.instant();
        Instant next = last.get().plusSeconds(cooldown.seconds());
        if (now.isBefore(next)) {
            return Optional.of(new Outcome.Refused(Refusal.ON_COOLDOWN, Optional.of(Duration.between(now, next))));
        }
        return Optional.empty();
    }

    private Outcome decideAndTake(Crate crate, Request request) {
        UUID player = request.player();
        Eligibility chances = eligibility.of(player, crate.rewards());
        long openingNumber = counts.count(player, crate.id()) + 1;
        if (crate.selection().enabled()) {
            return offerTheChoice(crate, request, chances, openingNumber);
        }
        DrawResult result =
                CrateDraw.over(crate.rewards()).draw(new DrawRequest(chances, openingNumber, crate.noRepeat()), random);
        if (result.isEmpty()) {
            return Outcome.Refused.of(Refusal.NOTHING_TO_GIVE);
        }
        if (request.spendKey()) {
            Optional<Outcome.Refused> unpaid = takeTheCost(crate, player);
            if (unpaid.isPresent()) {
                return unpaid.get();
            }
        }
        return write(crate, request, result, openingNumber);
    }

    private Outcome offerTheChoice(Crate crate, Request request, Eligibility chances, long openingNumber) {
        UUID player = request.player();
        List<Reward> allowed = new ArrayList<>();
        for (Reward reward : crate.rewards().rewards()) {
            boolean may = reward.permission().map(chances::hasPermission).orElse(true);
            if (may && !chances.isExhausted(reward.id()) && !crate.rewards().isLinkTarget(reward.id())) {
                allowed.add(reward);
            }
        }
        if (allowed.isEmpty()) {
            return Outcome.Refused.of(Refusal.NOTHING_TO_GIVE);
        }
        Optional<KeyPayment.Spent> spent = Optional.empty();
        if (request.spendKey()) {
            Optional<KeyPayment.Spent> taken =
                    keys.take(player, crate.key(), crate.id().value());
            if (taken.isEmpty()) {
                return Outcome.Refused.of(Refusal.NO_KEY);
            }
            if (!costs.take(player, crate.cost())) {
                keys.refund(taken.get(), crate.id().value());
                return Outcome.Refused.of(Refusal.CANNOT_PAY);
            }
            spent = taken;
        }
        counts.increase(player, crate.id(), 1);
        cooldowns.record(player, crate.id(), clock.instant());
        List<Reward> faces = new ArrayList<>(allowed);
        random.shuffle(faces);
        int shown = crate.selection().facesOver(faces.size());
        return new Outcome.Choosing(player, crate, List.copyOf(faces.subList(0, shown)), openingNumber, spent);
    }

    public Outcome.Opened keep(Outcome.Choosing choosing, List<Reward> taken) {
        Objects.requireNonNull(choosing, "choosing");
        Objects.requireNonNull(taken, "taken");
        Crate crate = choosing.crate();
        UUID player = choosing.player();
        Instant now = clock.instant();
        List<Win> wins = new ArrayList<>(taken.size());
        List<PendingReward> rows = new ArrayList<>(taken.size());
        for (Reward reward : taken) {
            GroupId group = crate.rewards().groupsOf(reward.id()).stream()
                    .findFirst()
                    .orElseGet(() -> new GroupId(crate.id().value()));
            wins.add(new Win.Chosen(group, reward.id()));
            this.wins.recordWin(player, reward.id(), now);
            log.record(new OpeningRecord(player, crate.id(), reward.id(), 1, now));
            rows.add(pending.add(rowFor(player, crate.id(), reward, now)));
        }
        return new Outcome.Opened(crate, new DrawResult(wins), rows, choosing.openingNumber());
    }

    public void giveBack(Outcome.Choosing choosing) {
        Objects.requireNonNull(choosing, "choosing");
        choosing.spent()
                .ifPresent(spent -> keys.refund(spent, choosing.crate().id().value()));
    }

    private Optional<Outcome.Refused> takeTheCost(Crate crate, UUID player) {
        Optional<KeyPayment.Spent> taken =
                keys.take(player, crate.key(), crate.id().value());
        if (taken.isEmpty()) {
            return Optional.of(Outcome.Refused.of(Refusal.NO_KEY));
        }
        if (!costs.take(player, crate.cost())) {
            keys.refund(taken.get(), crate.id().value());
            return Optional.of(Outcome.Refused.of(Refusal.CANNOT_PAY));
        }
        return Optional.empty();
    }

    private Outcome write(Crate crate, Request request, DrawResult result, long openingNumber) {
        UUID player = request.player();
        Instant now = clock.instant();
        counts.increase(player, crate.id(), 1);
        cooldowns.record(player, crate.id(), now);
        List<PendingReward> rows = new ArrayList<>(result.wins().size());
        for (Win win : result.wins()) {
            Optional<Reward> reward = crate.rewards().reward(win.reward());
            if (reward.isEmpty()) {
                continue;
            }
            wins.recordWin(player, win.reward(), now);
            log.record(new OpeningRecord(player, crate.id(), win.reward(), win.chance(), now));
            rows.add(pending.add(rowFor(player, crate.id(), reward.get(), now)));
        }
        return new Outcome.Opened(crate, result, rows, openingNumber);
    }

    private static PendingReward rowFor(UUID player, CrateId crate, Reward reward, Instant now) {
        RewardId id = reward.id();
        return new PendingReward(
                PendingReward.UNSAVED,
                player,
                Optional.of(crate),
                Optional.of(id),
                reward.display().name(),
                reward.grant().items(),
                reward.grant().commands(),
                reward.grant().money(),
                now);
    }
}
