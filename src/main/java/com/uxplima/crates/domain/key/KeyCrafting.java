package com.uxplima.crates.domain.key;

import java.util.List;
import java.util.Objects;

public record KeyCrafting(boolean enabled, boolean shapeless, int amount, String permission, List<String> recipe) {

    private static final KeyCrafting NONE = new KeyCrafting(false, false, 1, "", List.of());

    public KeyCrafting {
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(recipe, "recipe");
        recipe = List.copyOf(recipe);
        amount = Math.max(1, amount);
    }

    public static KeyCrafting none() {
        return NONE;
    }

    public boolean isCraftable() {
        return enabled && recipe.stream().anyMatch(entry -> entry != null && !entry.isBlank());
    }

    public boolean allows(java.util.function.Predicate<String> holds) {
        Objects.requireNonNull(holds, "holds");
        return permission.isBlank() || holds.test(permission);
    }
}
