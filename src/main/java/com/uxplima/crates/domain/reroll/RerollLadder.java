package com.uxplima.crates.domain.reroll;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public final class RerollLadder {

    private final List<RerollGroup> groups;

    private RerollLadder(List<RerollGroup> groups) {
        this.groups = List.copyOf(groups);
    }

    public static RerollLadder of(List<RerollGroup> groups) {
        Objects.requireNonNull(groups, "groups");
        for (RerollGroup group : groups) {
            for (RerollGroup other : groups) {
                if (group != other && group.id().equals(other.id())) {
                    throw new IllegalArgumentException("the reroll group id " + group.id() + " is written twice");
                }
            }
        }
        return new RerollLadder(groups);
    }

    public static RerollLadder empty() {
        return new RerollLadder(List.of());
    }

    public List<RerollGroup> groups() {
        return groups;
    }

    public Optional<RerollGroup> highestOf(Predicate<String> permissions) {
        Objects.requireNonNull(permissions, "permissions");
        RerollGroup best = null;
        for (RerollGroup group : groups) {
            if (!permissions.test(group.permission())) {
                continue;
            }
            if (best == null || group.priority() > best.priority()) {
                best = group;
            }
        }
        return Optional.ofNullable(best);
    }

    public int amountFor(Predicate<String> permissions) {
        return highestOf(permissions).map(RerollGroup::amount).orElse(0);
    }

    public Optional<RerollGroup> nextAbove(Predicate<String> permissions) {
        Objects.requireNonNull(permissions, "permissions");
        int held = highestOf(permissions).map(RerollGroup::priority).orElse(Integer.MIN_VALUE);
        RerollGroup next = null;
        for (RerollGroup group : groups) {
            if (permissions.test(group.permission()) || group.priority() <= held) {
                continue;
            }
            if (next == null || group.priority() < next.priority()) {
                next = group;
            }
        }
        return Optional.ofNullable(next);
    }
}
