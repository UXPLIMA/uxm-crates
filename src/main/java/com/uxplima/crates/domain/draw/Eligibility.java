package com.uxplima.crates.domain.draw;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import com.uxplima.crates.domain.RewardId;

public interface Eligibility {

    boolean hasPermission(String node);

    boolean isExhausted(RewardId reward);

    default double luck() {
        return 1;
    }

    static Eligibility everything() {
        return of(node -> true, reward -> false);
    }

    static Eligibility of(Predicate<String> permissions, Predicate<RewardId> exhausted) {
        return of(permissions, exhausted, 1);
    }

    static Eligibility of(Predicate<String> permissions, Predicate<RewardId> exhausted, double luck) {
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(exhausted, "exhausted");
        if (!Double.isFinite(luck) || luck <= 0) {
            throw new IllegalArgumentException("luck is a finite number above zero, got: " + luck);
        }
        Eligibility plain = plain(permissions, exhausted);
        return new Eligibility() {

            @Override
            public boolean hasPermission(String node) {
                return plain.hasPermission(node);
            }

            @Override
            public boolean isExhausted(RewardId reward) {
                return plain.isExhausted(reward);
            }

            @Override
            public double luck() {
                return luck;
            }
        };
    }

    private static Eligibility plain(Predicate<String> permissions, Predicate<RewardId> exhausted) {
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(exhausted, "exhausted");
        return new Eligibility() {

            @Override
            public boolean hasPermission(String node) {
                return permissions.test(node);
            }

            @Override
            public boolean isExhausted(RewardId reward) {
                return exhausted.test(reward);
            }
        };
    }

    static Eligibility holding(Set<String> permissions, Set<RewardId> exhausted) {
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(exhausted, "exhausted");
        Set<String> heldNodes = Set.copyOf(permissions);
        Set<RewardId> usedUp = Set.copyOf(exhausted);
        return of(heldNodes::contains, usedUp::contains);
    }
}
