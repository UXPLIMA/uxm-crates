package com.uxplima.crates.adapter.outbound.migration;

import java.util.List;
import java.util.Objects;

public record CrateDraft(
        String id,
        String name,
        String keyId,
        int keyAmount,
        long cooldownSeconds,
        List<String> positions,
        List<RewardDraft> rewards) {

    public CrateDraft {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(keyId, "keyId");
        positions = List.copyOf(positions);
        rewards = List.copyOf(rewards);
        if (id.isBlank()) {
            throw new IllegalArgumentException("a migrated crate needs an id");
        }
    }
}
