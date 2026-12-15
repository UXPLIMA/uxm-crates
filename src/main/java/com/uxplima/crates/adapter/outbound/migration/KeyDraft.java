package com.uxplima.crates.adapter.outbound.migration;

import java.util.List;
import java.util.Objects;

public record KeyDraft(String id, String name, String material, List<String> lore, boolean glow) {

    public KeyDraft {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(material, "material");
        lore = List.copyOf(lore);
        if (id.isBlank()) {
            throw new IllegalArgumentException("a migrated key needs an id");
        }
    }
}
