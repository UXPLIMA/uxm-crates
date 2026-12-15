package com.uxplima.crates.domain.reward;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.crates.domain.GroupId;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.RewardId;

public record RewardGroup(GroupId id, Localised name, List<Reward> rewards) {

    public RewardGroup {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(rewards, "rewards");
        rewards = List.copyOf(rewards);
        if (rewards.isEmpty()) {
            throw new IllegalArgumentException("group " + id + " has no reward in it");
        }
        Set<RewardId> seen = new LinkedHashSet<>();
        for (Reward reward : rewards) {
            if (!seen.add(reward.id())) {
                throw new IllegalArgumentException("group " + id + " names the reward " + reward.id() + " twice");
            }
        }
    }

    public static RewardGroup of(GroupId id, List<Reward> rewards) {
        return new RewardGroup(id, Localised.of(id.value()), rewards);
    }

    public Optional<Reward> reward(RewardId rewardId) {
        for (Reward reward : rewards) {
            if (reward.id().equals(rewardId)) {
                return Optional.of(reward);
            }
        }
        return Optional.empty();
    }
}
