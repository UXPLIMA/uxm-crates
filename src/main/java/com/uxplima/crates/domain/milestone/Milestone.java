package com.uxplima.crates.domain.milestone;

import java.util.List;
import java.util.Objects;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;

public record Milestone(int openings, Localised name, List<ItemSpec> items, List<String> commands, boolean automatic) {

    public Milestone {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(commands, "commands");
        items = List.copyOf(items);
        commands = List.copyOf(commands);
        if (openings < 1) {
            throw new IllegalArgumentException("a milestone is reached at one opening or more, got: " + openings);
        }
    }

    public boolean reachedAt(long openings) {
        return openings >= this.openings;
    }
}
