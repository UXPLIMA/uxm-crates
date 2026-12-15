package com.uxplima.crates.domain.reward;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.crates.domain.GroupId;
import com.uxplima.crates.domain.RewardId;

public final class RewardTable {

    private final List<RewardGroup> groups;
    private final Map<RewardId, Reward> byId;
    private final Map<RewardId, List<GroupId>> groupsOf;
    private final Set<RewardId> linkTargets;
    private final Optional<Reward> fallback;

    private RewardTable(List<RewardGroup> groups) {
        this.groups = List.copyOf(groups);
        Map<RewardId, Reward> index = new LinkedHashMap<>();
        Map<RewardId, List<GroupId>> owners = new LinkedHashMap<>();
        for (RewardGroup group : this.groups) {
            for (Reward reward : group.rewards()) {
                Reward previous = index.putIfAbsent(reward.id(), reward);
                if (previous != null && !previous.equals(reward)) {
                    throw new IllegalArgumentException("the reward id " + reward.id()
                            + " is written twice in one crate, and the two definitions differ");
                }
                owners.computeIfAbsent(reward.id(), id -> new ArrayList<>()).add(group.id());
            }
        }
        this.byId = Collections.unmodifiableMap(index);
        Map<RewardId, List<GroupId>> frozen = new LinkedHashMap<>();
        for (Map.Entry<RewardId, List<GroupId>> entry : owners.entrySet()) {
            frozen.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        this.groupsOf = Map.copyOf(frozen);
        this.linkTargets = readLinkTargets(index);
        this.fallback = readFallback(index.values());
    }

    public static RewardTable of(List<RewardGroup> groups) {
        Objects.requireNonNull(groups, "groups");
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("a crate needs at least one reward group");
        }
        Set<GroupId> seen = new LinkedHashSet<>();
        for (RewardGroup group : groups) {
            if (!seen.add(group.id())) {
                throw new IllegalArgumentException("the group id " + group.id() + " is used twice in one crate");
            }
        }
        return new RewardTable(groups);
    }

    public List<RewardGroup> groups() {
        return groups;
    }

    public List<Reward> rewards() {
        return List.copyOf(byId.values());
    }

    public Optional<Reward> reward(RewardId id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<GroupId> groupsOf(RewardId id) {
        return groupsOf.getOrDefault(id, List.of());
    }

    public boolean isLinkTarget(RewardId id) {
        return linkTargets.contains(id);
    }

    public Optional<Reward> fallback() {
        return fallback;
    }

    private static Set<RewardId> readLinkTargets(Map<RewardId, Reward> index) {
        Set<RewardId> targets = new LinkedHashSet<>();
        for (Reward reward : index.values()) {
            for (RewardId linked : reward.linked()) {
                if (!index.containsKey(linked)) {
                    throw new IllegalArgumentException(
                            "the reward " + reward.id() + " links to " + linked + ", which this crate does not have");
                }
                targets.add(linked);
            }
        }
        return Set.copyOf(targets);
    }

    private static Optional<Reward> readFallback(Iterable<Reward> rewards) {
        List<Reward> marked = new ArrayList<>();
        for (Reward reward : rewards) {
            if (reward.fallback()) {
                marked.add(reward);
            }
        }
        if (marked.size() > 1) {
            throw new IllegalArgumentException("a crate has one fallback reward at most, and this one has "
                    + marked.size() + ": " + marked.stream().map(Reward::id).toList());
        }
        return marked.isEmpty() ? Optional.empty() : Optional.of(marked.get(0));
    }
}
