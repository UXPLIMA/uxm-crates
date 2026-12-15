package com.uxplima.crates.domain.reroll;

import java.util.Objects;

import com.uxplima.crates.domain.Localised;

public record RerollGroup(String id, String permission, int amount, Localised refusal, int priority) {

    public RerollGroup {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(refusal, "refusal");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a reroll group id must not be blank");
        }
        if (permission.isBlank()) {
            throw new IllegalArgumentException("reroll group " + id + " has a blank permission");
        }
        if (amount < 0) {
            throw new IllegalArgumentException("a reroll amount is never negative, got: " + amount);
        }
    }
}
