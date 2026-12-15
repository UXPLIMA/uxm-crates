package com.uxplima.crates.domain.draw;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardGroup;
import com.uxplima.crates.domain.reward.RewardTable;

public final class EffectiveWeights {

    private final RewardTable table;

    public EffectiveWeights(RewardTable table) {
        this.table = Objects.requireNonNull(table, "table");
    }

    public double of(Reward reward, Eligibility eligibility) {
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(eligibility, "eligibility");
        if (table.isLinkTarget(reward.id())) {
            return 0;
        }
        if (eligibility.isExhausted(reward.id())) {
            return 0;
        }
        if (reward.permission().isPresent()
                && !eligibility.hasPermission(reward.permission().get())) {
            return 0;
        }
        return reward.luck() ? reward.weight() * eligibility.luck() : reward.weight();
    }

    public double totalOf(RewardGroup group, Eligibility eligibility) {
        Objects.requireNonNull(group, "group");
        double total = 0;
        for (Reward reward : group.rewards()) {
            total += of(reward, eligibility);
        }
        return total;
    }

    public List<Odds> odds(RewardGroup group, Eligibility eligibility) {
        Objects.requireNonNull(group, "group");
        double total = totalOf(group, eligibility);
        List<Odds> odds = new ArrayList<>(group.rewards().size());
        for (Reward reward : group.rewards()) {
            double effective = of(reward, eligibility);
            odds.add(new Odds(reward.id(), reward.weight(), total > 0 ? effective / total : 0));
        }
        return List.copyOf(odds);
    }

    public List<Odds> odds(Eligibility eligibility) {
        List<Odds> odds = new ArrayList<>();
        for (RewardGroup group : table.groups()) {
            odds.addAll(odds(group, eligibility));
        }
        return List.copyOf(odds);
    }

    public Optional<Odds> odds(RewardId reward, Eligibility eligibility) {
        Objects.requireNonNull(reward, "reward");
        Optional<Reward> found = table.reward(reward);
        return found.map(written -> new Odds(reward, written.weight(), chanceOf(reward, eligibility)));
    }

    public double chanceOf(RewardId reward, Eligibility eligibility) {
        Objects.requireNonNull(reward, "reward");
        double missed = 1;
        for (RewardGroup group : table.groups()) {
            Optional<Reward> inGroup = group.reward(reward);
            if (inGroup.isEmpty()) {
                continue;
            }
            double total = totalOf(group, eligibility);
            double chance = total > 0 ? of(inGroup.get(), eligibility) / total : 0;
            missed *= 1 - chance;
        }
        return 1 - missed;
    }

    public RewardTable table() {
        return table;
    }
}
