package com.uxplima.crates.adapter.outbound.migration;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record RewardDraft(
        String id,
        String name,
        double weight,
        List<String> items,
        List<String> commands,
        Optional<String> icon,
        Optional<Integer> playerLimit) {

    public RewardDraft {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(playerLimit, "playerLimit");
        items = List.copyOf(items);
        commands = List.copyOf(commands);
        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException("a migrated weight is a finite number of zero or more");
        }
    }
}
