package com.uxplima.crates.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.draw.EffectiveWeights;
import com.uxplima.crates.domain.draw.Eligibility;
import com.uxplima.crates.domain.draw.Odds;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardGroup;

public final class ReadOdds {

    public record GroupOdds(RewardGroup group, List<Line> lines) {

        public GroupOdds {
            Objects.requireNonNull(group, "group");
            lines = List.copyOf(lines);
        }
    }

    public record Line(RewardGroup group, Reward reward, Odds odds, boolean exhausted) {

        public Line {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(reward, "reward");
            Objects.requireNonNull(odds, "odds");
        }
    }

    public record Preview(Crate crate, List<GroupOdds> groups) {

        public Preview {
            Objects.requireNonNull(crate, "crate");
            groups = List.copyOf(groups);
        }

        public List<Line> lines() {
            List<Line> all = new ArrayList<>();
            for (GroupOdds group : groups) {
                all.addAll(group.lines());
            }
            return List.copyOf(all);
        }
    }

    private final CrateCatalog crates;
    private final RewardEligibility eligibility;

    public ReadOdds(CrateCatalog crates, RewardEligibility eligibility) {
        this.crates = Objects.requireNonNull(crates, "crates");
        this.eligibility = Objects.requireNonNull(eligibility, "eligibility");
    }

    public Optional<Preview> of(UUID player, CrateId crate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        return crates.find(crate).map(found -> of(found, eligibility.of(player, found.rewards())));
    }

    public Preview of(Crate crate, Eligibility chances) {
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(chances, "chances");
        EffectiveWeights weights = new EffectiveWeights(crate.rewards());
        List<GroupOdds> groups = new ArrayList<>(crate.rewards().groups().size());
        for (RewardGroup group : crate.rewards().groups()) {
            List<Odds> odds = weights.odds(group, chances);
            List<Line> lines = new ArrayList<>(odds.size());
            for (int index = 0; index < group.rewards().size(); index++) {
                Reward reward = group.rewards().get(index);
                lines.add(new Line(group, reward, odds.get(index), chances.isExhausted(reward.id())));
            }
            groups.add(new GroupOdds(group, lines));
        }
        return new Preview(crate, groups);
    }

    public Optional<Odds> chanceOf(UUID player, CrateId crate, RewardId reward) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(reward, "reward");
        return crates.find(crate)
                .flatMap(found ->
                        new EffectiveWeights(found.rewards()).odds(reward, eligibility.of(player, found.rewards())));
    }
}
