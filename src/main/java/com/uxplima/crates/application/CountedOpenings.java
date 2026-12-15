package com.uxplima.crates.application;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.ObjLongConsumer;

import com.uxplima.crates.application.port.OpeningCounts;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.uxmlib.board.Board;

public final class CountedOpenings implements OpeningCounts {

    public static final Board OPENED = Board.counter("opened");

    private final OpeningCounts counts;
    private final ObjLongConsumer<UUID> boards;

    public CountedOpenings(OpeningCounts counts, ObjLongConsumer<UUID> boards) {
        this.counts = Objects.requireNonNull(counts, "counts");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    @Override
    public long count(UUID player, CrateId crate) {
        return counts.count(player, crate);
    }

    @Override
    public long total(UUID player) {
        return counts.total(player);
    }

    @Override
    public Map<CrateId, Long> all(UUID player) {
        return counts.all(player);
    }

    @Override
    public long increase(UUID player, CrateId crate, int by) {
        long now = counts.increase(player, crate, by);
        if (by > 0) {
            boards.accept(player, by);
        }
        return now;
    }
}
