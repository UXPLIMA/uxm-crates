package com.uxplima.crates.application;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.OpeningLog;
import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.application.port.WinCounts;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.draw.CrateDraw;
import com.uxplima.crates.domain.draw.DrawRequest;
import com.uxplima.crates.domain.draw.DrawResult;
import com.uxplima.crates.domain.draw.Eligibility;
import com.uxplima.crates.domain.draw.RandomSource;
import com.uxplima.crates.domain.draw.Win;
import com.uxplima.crates.domain.log.OpeningRecord;
import com.uxplima.crates.domain.reroll.RerollLadder;
import com.uxplima.crates.domain.reroll.RerollPrice;
import com.uxplima.crates.domain.reward.PendingReward;
import com.uxplima.crates.domain.reward.Reward;

public final class RerollOpening {

    public enum Refusal {
        NONE_LEFT,

        ALREADY_TAKEN,

        NOTHING_TO_GIVE
    }

    public sealed interface Outcome {

        List<PendingReward> decided();

        record Rolled(Crate crate, DrawResult result, List<PendingReward> decided) implements Outcome {

            public Rolled {
                Objects.requireNonNull(crate, "crate");
                Objects.requireNonNull(result, "result");
                decided = List.copyOf(decided);
            }
        }

        record Refused(Refusal reason, List<PendingReward> decided) implements Outcome {

            public Refused {
                Objects.requireNonNull(reason, "reason");
                decided = List.copyOf(decided);
            }
        }
    }

    private final RewardEligibility eligibility;
    private final CountRerolls rerolls;
    private final WinCounts wins;
    private final PendingRewards pending;
    private final OpeningLog log;
    private final RandomSource random;
    private final Clock clock;

    public RerollOpening(
            RewardEligibility eligibility,
            CountRerolls rerolls,
            WinCounts wins,
            PendingRewards pending,
            OpeningLog log,
            RandomSource random,
            Clock clock) {
        this.eligibility = Objects.requireNonNull(eligibility, "eligibility");
        this.rerolls = Objects.requireNonNull(rerolls, "rerolls");
        this.wins = Objects.requireNonNull(wins, "wins");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.log = Objects.requireNonNull(log, "log");
        this.random = Objects.requireNonNull(random, "random");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Outcome roll(
            UUID player,
            Crate crate,
            List<PendingReward> current,
            long openingNumber,
            int usedThisOpening,
            RerollLadder ladder) {
        return roll(player, crate, current, openingNumber, usedThisOpening, ladder, RerollPrice.free());
    }

    public Outcome roll(
            UUID player,
            Crate crate,
            List<PendingReward> current,
            long openingNumber,
            int usedThisOpening,
            RerollLadder ladder,
            RerollPrice price) {
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(ladder, "ladder");
        if (!stillWaiting(player, current)) {
            return new Outcome.Refused(Refusal.ALREADY_TAKEN, current);
        }
        takeBack(player, current);
        DrawResult result = drawAgain(player, crate, openingNumber);
        if (result.isEmpty()) {
            return new Outcome.Refused(Refusal.NOTHING_TO_GIVE, putBack(player, current));
        }
        if (!rerolls.use(player, ladder, usedThisOpening, price)) {
            return new Outcome.Refused(Refusal.NONE_LEFT, putBack(player, current));
        }
        return new Outcome.Rolled(crate, result, write(player, crate, result));
    }

    private boolean stillWaiting(UUID player, List<PendingReward> current) {
        for (PendingReward row : current) {
            if (pending.find(player, row.id()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void takeBack(UUID player, List<PendingReward> current) {
        for (PendingReward row : current) {
            pending.remove(player, row.id());
            row.reward().ifPresent(reward -> wins.forgetWin(player, reward));
        }
    }

    private List<PendingReward> putBack(UUID player, List<PendingReward> current) {
        List<PendingReward> restored = new ArrayList<>(current.size());
        Instant now = clock.instant();
        for (PendingReward row : current) {
            row.reward().ifPresent(reward -> wins.recordWin(player, reward, now));
            restored.add(pending.add(row.withId(PendingReward.UNSAVED)));
        }
        return List.copyOf(restored);
    }

    private DrawResult drawAgain(UUID player, Crate crate, long openingNumber) {
        Eligibility chances = eligibility.of(player, crate.rewards());
        return CrateDraw.over(crate.rewards()).draw(new DrawRequest(chances, openingNumber, crate.noRepeat()), random);
    }

    private List<PendingReward> write(UUID player, Crate crate, DrawResult result) {
        CrateId id = crate.id();
        Instant now = clock.instant();
        List<PendingReward> rows = new ArrayList<>(result.wins().size());
        for (Win win : result.wins()) {
            Optional<Reward> reward = crate.rewards().reward(win.reward());
            if (reward.isEmpty()) {
                continue;
            }
            wins.recordWin(player, win.reward(), now);
            log.record(new OpeningRecord(player, id, win.reward(), win.chance(), now));
            rows.add(pending.add(rowFor(player, id, reward.get(), now)));
        }
        return List.copyOf(rows);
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
