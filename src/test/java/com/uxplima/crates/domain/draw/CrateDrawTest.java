package com.uxplima.crates.domain.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.uxplima.crates.domain.GroupId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.reward.Guarantee;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardDisplay;
import com.uxplima.crates.domain.reward.RewardGrant;
import com.uxplima.crates.domain.reward.RewardGroup;
import com.uxplima.crates.domain.reward.RewardLimits;
import com.uxplima.crates.domain.reward.RewardTable;
import org.junit.jupiter.api.Test;

class CrateDrawTest {

    private static Reward reward(String id, double weight) {
        return Reward.of(new RewardId(id), weight);
    }

    private static Reward reward(
            String id,
            double weight,
            Optional<String> permission,
            Optional<Guarantee> guarantee,
            List<String> linked,
            boolean fallback,
            boolean luck) {
        return new Reward(
                new RewardId(id),
                weight,
                RewardDisplay.named(id),
                RewardGrant.nothing(),
                RewardLimits.none(),
                permission,
                guarantee,
                linked.stream().map(RewardId::new).toList(),
                false,
                fallback,
                false,
                luck);
    }

    private static RewardGroup group(String id, Reward... rewards) {
        return RewardGroup.of(new GroupId(id), List.of(rewards));
    }

    private static List<String> drawn(RewardTable table, DrawRequest request, double... rolls) {
        return CrateDraw.over(table).draw(request, RandomSource.of(rolls)).rewards().stream()
                .map(RewardId::value)
                .toList();
    }

    private static DrawRequest opening(long number, boolean noRepeat) {
        return new DrawRequest(Eligibility.everything(), number, noRepeat);
    }

    @Test
    void theRollLandsOnTheRewardWhoseShareItFallsIn() {
        RewardTable table = RewardTable.of(List.of(group("main", reward("coal", 3), reward("diamond", 1))));

        assertThat(drawn(table, DrawRequest.first(), 0.74)).containsExactly("coal");
        assertThat(drawn(table, DrawRequest.first(), 0.75)).containsExactly("diamond");
    }

    @Test
    void eachGroupGivesOneReward() {
        RewardTable table =
                RewardTable.of(List.of(group("items", reward("coal", 1)), group("money", reward("coins", 1))));

        assertThat(drawn(table, DrawRequest.first(), 0.1)).containsExactly("coal", "coins");
    }

    @Test
    void aRewardBehindAPermissionIsNeverDrawnWithoutIt() {
        Reward vip = reward("vip", 100, Optional.of("crates.vip"), Optional.empty(), List.of(), false, false);
        RewardTable table = RewardTable.of(List.of(group("main", reward("coal", 1), vip)));
        DrawRequest noVip = new DrawRequest(Eligibility.holding(Set.of(), Set.of()), 1, false);

        assertThat(drawn(table, noVip, 0.99)).containsExactly("coal");
        assertThat(CrateDraw.over(table).weights().chanceOf(new RewardId("vip"), noVip.eligibility()))
                .isZero();
    }

    @Test
    void anExhaustedRewardIsLeftOut() {
        RewardTable table = RewardTable.of(List.of(group("main", reward("coal", 1), reward("diamond", 1))));
        DrawRequest used = new DrawRequest(Eligibility.holding(Set.of(), Set.of(new RewardId("diamond"))), 1, false);

        assertThat(drawn(table, used, 0.99)).containsExactly("coal");
    }

    @Test
    void luckMultipliesOnlyTheRewardsThatTakeIt() {
        Reward lucky = reward("diamond", 1, Optional.empty(), Optional.empty(), List.of(), false, true);
        RewardTable table = RewardTable.of(List.of(
                group("main", reward("coal", 1, Optional.empty(), Optional.empty(), List.of(), false, false), lucky)));
        Eligibility doubled = Eligibility.of(node -> true, id -> false, 3);

        assertThat(CrateDraw.over(table).weights().chanceOf(new RewardId("diamond"), doubled))
                .isCloseTo(0.75, within(1e-9));
    }

    @Test
    void aGuaranteeFiresOnItsOpeningWhateverTheRoll() {
        Reward pity = reward(
                "legend", 0.001, Optional.empty(), Optional.of(new Guarantee.EveryNth(10)), List.of(), false, false);
        RewardTable table = RewardTable.of(List.of(group("main", reward("coal", 1000), pity)));

        assertThat(drawn(table, opening(9, false), 0.0)).containsExactly("coal");
        assertThat(drawn(table, opening(10, false), 0.0)).containsExactly("legend");
        assertThat(new Guarantee.OnceAt(5).firesAt(5)).isTrue();
        assertThat(new Guarantee.OnceAt(5).firesAt(10)).isFalse();
    }

    @Test
    void theFallbackIsGivenWhenNothingElseCanBe() {
        Reward vip = reward("vip", 1, Optional.of("crates.vip"), Optional.empty(), List.of(), false, false);
        Reward consolation = reward("dirt", 0, Optional.empty(), Optional.empty(), List.of(), true, false);
        RewardTable table = RewardTable.of(List.of(group("main", vip, consolation)));
        DrawRequest noVip = new DrawRequest(Eligibility.holding(Set.of(), Set.of()), 1, false);

        assertThat(drawn(table, noVip, 0.5)).containsExactly("dirt");
    }

    @Test
    void aLinkedRewardComesWithItsWinnerAndIsNeverDrawnAlone() {
        Reward sword = reward("sword", 1, Optional.empty(), Optional.empty(), List.of("sheath"), false, false);
        RewardTable table = RewardTable.of(List.of(group("main", sword, reward("sheath", 50))));

        assertThat(drawn(table, DrawRequest.first(), 0.99)).containsExactly("sword", "sheath");
    }

    @Test
    void withoutNoRepeatTheSameRewardMayComeFromTwoGroups() {
        RewardTable table =
                RewardTable.of(List.of(group("first", reward("key", 1)), group("second", reward("key", 1))));

        CrateDraw draw = CrateDraw.over(table);
        DrawResult result = draw.draw(opening(1, false), RandomSource.of(0.5));

        assertThat(result.wins()).hasSize(2);
    }

    @Test
    void withNoRepeatASecondGroupPicksAnotherRewardWhileItCan() {
        RewardTable table = RewardTable.of(
                List.of(group("first", reward("key", 1)), group("second", reward("key", 1), reward("gem", 1))));

        assertThat(drawn(table, opening(1, true), 0.0)).containsExactly("key", "gem");
    }

    @Test
    void withNoRepeatARewardRepeatsOnlyWhenNothingElseIsLeft() {
        RewardTable table =
                RewardTable.of(List.of(group("first", reward("key", 1)), group("second", reward("key", 1))));

        assertThat(CrateDraw.over(table)
                        .draw(opening(1, true), RandomSource.of(0.5))
                        .wins())
                .hasSize(2);
    }

    @Test
    void aChanceAcrossGroupsCountsEveryGroupItIsIn() {
        RewardTable table = RewardTable.of(List.of(
                group("a", reward("key", 1), reward("coal", 1)), group("b", reward("key", 1), reward("coal", 1))));

        assertThat(CrateDraw.over(table).weights().chanceOf(new RewardId("key"), Eligibility.everything()))
                .isCloseTo(0.75, within(1e-9));
    }

    @Test
    void anOpeningCountsFromOneAndLuckIsPositive() {
        assertThatThrownBy(() -> new DrawRequest(Eligibility.everything(), 0, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Eligibility.of(node -> true, id -> false, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
