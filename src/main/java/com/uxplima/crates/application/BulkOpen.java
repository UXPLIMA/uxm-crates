package com.uxplima.crates.application;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.KeyPayment;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.draw.Win;
import com.uxplima.crates.domain.reward.PendingReward;

public final class BulkOpen {

    public record Summary(
            CrateId crate,
            int opened,
            int asked,
            Map<RewardId, Integer> wonCounts,
            List<PendingReward> decided,
            Optional<OpenCrate.Outcome.Refused> refusal,
            boolean capped) {

        public Summary {
            Objects.requireNonNull(crate, "crate");
            Objects.requireNonNull(refusal, "refusal");
            wonCounts = Map.copyOf(wonCounts);
            decided = List.copyOf(decided);
        }

        public Optional<OpenCrate.Refusal> stopped() {
            return refusal.map(OpenCrate.Outcome.Refused::reason);
        }

        public boolean isEmpty() {
            return opened == 0;
        }
    }

    private final OpenCrate open;
    private final CrateCatalog crates;
    private final KeyPayment keys;

    public BulkOpen(OpenCrate open, CrateCatalog crates, KeyPayment keys) {
        this.open = Objects.requireNonNull(open, "open");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.keys = Objects.requireNonNull(keys, "keys");
    }

    public Summary run(UUID player, CrateId crate, int serverCap) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Optional<Crate> found = crates.find(crate);
        if (found.isEmpty()) {
            return refused(crate, 0, OpenCrate.Refusal.UNKNOWN_CRATE);
        }
        int ceiling = Math.max(1, found.get().bulk().capOr(serverCap));
        int possible = found.get().key().needed() ? possible(player, found.get()) : ceiling;
        int wanted = Math.min(possible, ceiling);
        if (wanted < 1) {
            return refused(crate, 0, OpenCrate.Refusal.NO_KEY);
        }
        return loop(player, crate, wanted, possible > ceiling);
    }

    private int possible(UUID player, Crate crate) {
        return keys.available(player, crate.key()) / crate.key().amount();
    }

    private Summary loop(UUID player, CrateId crate, int wanted, boolean capped) {
        Map<RewardId, Integer> counts = new LinkedHashMap<>();
        List<PendingReward> rows = new ArrayList<>();
        int opened = 0;
        for (int attempt = 0; attempt < wanted; attempt++) {
            OpenCrate.Outcome outcome = open.run(OpenCrate.Request.byCommand(player, crate));
            if (outcome instanceof OpenCrate.Outcome.Refused refused) {
                return new Summary(crate, opened, wanted, counts, rows, Optional.of(refused), capped);
            }
            OpenCrate.Outcome.Opened done = (OpenCrate.Outcome.Opened) outcome;
            opened++;
            rows.addAll(done.decided());
            for (Win win : done.result().wins()) {
                counts.merge(win.reward(), 1, Integer::sum);
            }
        }
        return new Summary(crate, opened, wanted, counts, rows, Optional.empty(), capped);
    }

    private static Summary refused(CrateId crate, int opened, OpenCrate.Refusal reason) {
        return new Summary(
                crate, opened, 0, Map.of(), List.of(), Optional.of(OpenCrate.Outcome.Refused.of(reason)), false);
    }
}
