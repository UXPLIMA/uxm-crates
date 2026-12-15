package com.uxplima.crates.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.uxplima.crates.adapter.outbound.CratesBoardText;
import com.uxplima.crates.application.port.OpeningCounts;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.uxmlib.board.BoardText;
import org.junit.jupiter.api.Test;

class OpenedBoardTest {

    private static final UUID ALICE = UUID.randomUUID();
    private static final CrateId VOTE = new CrateId("vote");

    @Test
    void everyOpeningCountsOnTheOpenedBoard() {
        List<Long> counted = new ArrayList<>();
        CountedOpenings counts = new CountedOpenings(new FakeCounts(), (player, opened) -> counted.add(opened));

        counts.increase(ALICE, VOTE, 1);
        counts.increase(ALICE, VOTE, 3);
        counts.increase(ALICE, VOTE, 0);

        assertThat(counted).containsExactly(1L, 3L);
        assertThat(counts.total(ALICE)).isEqualTo(4);
        assertThat(CountedOpenings.OPENED.word()).isEqualTo("opened");
    }

    @Test
    void theBoardSpeaksInTheCatalogueWords() {
        CratesBoardText text =
                new CratesBoardText((key, reader, values) -> key.name() + new java.util.TreeMap<>(values));

        assertThat(text.nobody(null)).isEqualTo("PLACEHOLDER_NOBODY{}");
        assertThat(text.none(ALICE)).isEqualTo("PLACEHOLDER_NONE{}");
        assertThat(text.resets(null, new BoardText.Left.Days(4, 1)))
                .isEqualTo("PLACEHOLDER_RESETS_DAYS{days=4, hours=1}");
        assertThat(text.resets(null, new BoardText.Left.Minutes(12)))
                .isEqualTo("PLACEHOLDER_RESETS_MINUTES{minutes=12}");
    }

    private static final class FakeCounts implements OpeningCounts {

        private final Map<UUID, Long> opened = new HashMap<>();

        @Override
        public long count(UUID player, CrateId crate) {
            return opened.getOrDefault(player, 0L);
        }

        @Override
        public long total(UUID player) {
            return opened.getOrDefault(player, 0L);
        }

        @Override
        public Map<CrateId, Long> all(UUID player) {
            return Map.of(VOTE, total(player));
        }

        @Override
        public long increase(UUID player, CrateId crate, int by) {
            return opened.merge(player, (long) by, Long::sum);
        }
    }
}
