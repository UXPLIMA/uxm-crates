package com.uxplima.crates.domain;

public record RewardId(String value) {

    public RewardId {
        value = Identifiers.check("reward id", value);
    }

    @Override
    public String toString() {
        return value;
    }
}
