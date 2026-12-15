package com.uxplima.crates.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record ItemSpec(
        String material,
        int amount,
        Optional<Localised> name,
        List<Localised> lore,
        boolean glow,
        Optional<Integer> customModelData,
        Optional<String> itemModel,
        Optional<String> written) {

    public ItemSpec(
            String material,
            int amount,
            Optional<Localised> name,
            List<Localised> lore,
            boolean glow,
            Optional<Integer> customModelData,
            Optional<String> itemModel) {
        this(material, amount, name, lore, glow, customModelData, itemModel, Optional.empty());
    }

    public ItemSpec {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(customModelData, "customModelData");
        Objects.requireNonNull(itemModel, "itemModel");
        Objects.requireNonNull(written, "written");
        if (material.isBlank()) {
            throw new IllegalArgumentException("an item must name a material");
        }
        if (amount < 1 || amount > 64) {
            throw new IllegalArgumentException("an item amount is between 1 and 64, got: " + amount);
        }
        lore = List.copyOf(lore);
    }

    public static ItemSpec of(String material, int amount) {
        return new ItemSpec(material, amount, Optional.empty(), List.of(), false, Optional.empty(), Optional.empty());
    }
}
