package com.uxplima.crates.domain.key;

import java.util.Objects;

import com.uxplima.crates.domain.KeyId;

public record KeyRequirement(KeyId key, int amount, KeyKind kind) {

    public KeyRequirement {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(kind, "kind");
        if (amount < 0) {
            throw new IllegalArgumentException("a crate cannot cost fewer than no keys, got: " + amount);
        }
    }

    public static KeyRequirement none() {
        return new KeyRequirement(new KeyId("none"), 0, KeyKind.EITHER);
    }

    public boolean needed() {
        return amount > 0;
    }

    public static KeyRequirement one(KeyId key) {
        return new KeyRequirement(key, 1, KeyKind.EITHER);
    }
}
