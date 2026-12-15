package com.uxplima.crates.domain.reroll;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.crate.OpenCooldown;
import com.uxplima.crates.domain.reward.WinLimit;
import org.junit.jupiter.api.Test;

class RerollRulesTest {

    private static RerollGroup group(String id, int amount, int priority) {
        return new RerollGroup(id, "crates.reroll." + id, amount, Localised.of(id), priority);
    }

    private static final RerollLadder LADDER =
            RerollLadder.of(List.of(group("vip", 1, 10), group("mvp", 3, 20), group("legend", 5, 30)));

    private static Predicate<String> holding(String... nodes) {
        return Set.of(nodes)::contains;
    }

    @Test
    void theHighestGroupHeldSetsTheRerolls() {
        assertThat(LADDER.amountFor(holding("crates.reroll.vip", "crates.reroll.mvp")))
                .isEqualTo(3);
        assertThat(LADDER.amountFor(holding())).isZero();
    }

    @Test
    void theNextGroupIsTheLowestOneAboveWhatIsHeld() {
        assertThat(LADDER.nextAbove(holding("crates.reroll.vip")))
                .map(RerollGroup::id)
                .contains("mvp");
        assertThat(LADDER.nextAbove(holding())).map(RerollGroup::id).contains("vip");
        assertThat(LADDER.nextAbove(holding("crates.reroll.legend"))).isEmpty();
    }

    @Test
    void aGroupIdIsWrittenOnce() {
        assertThatThrownBy(() -> RerollLadder.of(List.of(group("vip", 1, 1), group("vip", 2, 2))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aBoughtRerollNeedsAPriceAndRespectsItsCap() {
        RerollPrice capped = new RerollPrice("exp", "50", 2);

        assertThat(capped.allows(1)).isTrue();
        assertThat(capped.allows(2)).isFalse();
        assertThat(new RerollPrice("exp", "50", 0).allows(1000)).isTrue();
        assertThat(RerollPrice.free().allows(0)).isFalse();
    }

    @Test
    void aWinLimitIsReachedAtItsAmount() {
        assertThat(WinLimit.of(3).reached(2)).isFalse();
        assertThat(WinLimit.of(3).reached(3)).isTrue();
        assertThatThrownBy(() -> WinLimit.of(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new WinLimit(1, java.util.Optional.of(Duration.ZERO)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anOpeningCooldownWaitsItsSecondsOrForever() {
        Instant last = Instant.parse("2030-01-01T00:00:00Z");

        assertThat(new OpenCooldown(60).nextOpeningAfter(last)).contains(last.plusSeconds(60));
        assertThat(OpenCooldown.onceOnly().nextOpeningAfter(last)).contains(Instant.MAX);
        assertThat(OpenCooldown.none().nextOpeningAfter(last)).isEmpty();
        assertThatThrownBy(() -> new OpenCooldown(-2)).isInstanceOf(IllegalArgumentException.class);
    }
}
