package com.uxplima.crates.domain.reward;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;

public record RewardDisplay(
        Localised name, Optional<ItemSpec> icon, List<Localised> lore, Optional<Rarity> rarity, int order) {

    public static final int DEFAULT_ORDER = 1000;

    public RewardDisplay(Localised name, Optional<ItemSpec> icon, List<Localised> lore, Optional<Rarity> rarity) {
        this(name, icon, lore, rarity, DEFAULT_ORDER);
    }

    public RewardDisplay {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(rarity, "rarity");
        lore = List.copyOf(lore);
    }

    public static RewardDisplay named(String name) {
        return new RewardDisplay(Localised.of(name), Optional.empty(), List.of(), Optional.empty());
    }
}
