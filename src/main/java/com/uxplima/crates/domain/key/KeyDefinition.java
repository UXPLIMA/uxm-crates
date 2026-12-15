package com.uxplima.crates.domain.key;

import java.util.Objects;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.Localised;

public record KeyDefinition(
        KeyId id, Localised name, ItemSpec item, boolean tradeable, KeyCrafting crafting, KeyMenu menu) {

    public KeyDefinition(KeyId id, Localised name, ItemSpec item) {
        this(id, name, item, false, KeyCrafting.none(), KeyMenu.plain());
    }

    public KeyDefinition(KeyId id, Localised name, ItemSpec item, boolean tradeable) {
        this(id, name, item, tradeable, KeyCrafting.none(), KeyMenu.plain());
    }

    public KeyDefinition(KeyId id, Localised name, ItemSpec item, boolean tradeable, KeyCrafting crafting) {
        this(id, name, item, tradeable, crafting, KeyMenu.plain());
    }

    public KeyDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(crafting, "crafting");
        Objects.requireNonNull(menu, "menu");
    }
}
