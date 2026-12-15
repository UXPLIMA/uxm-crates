package com.uxplima.crates.adapter.outbound;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.Plugin;

import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyCrafting;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.uxmlib.item.Recipes;

public final class KeyRecipes {

    private static final String PREFIX = "key-";

    private final Plugin plugin;
    private final KeyCatalog keys;
    private final KeyItems items;
    private final Consumer<String> problems;
    private final Locale fallback;

    private volatile Map<NamespacedKey, KeyId> registered = Map.of();

    public KeyRecipes(Plugin plugin, KeyCatalog keys, KeyItems items, Locale fallback, Consumer<String> problems) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.items = Objects.requireNonNull(items, "items");
        this.fallback = Objects.requireNonNull(fallback, "fallback");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public void reload() {
        unregisterAll();
        Map<NamespacedKey, KeyId> found = new LinkedHashMap<>();
        for (KeyDefinition key : keys.all()) {
            recipeOf(key).ifPresent(recipe -> {
                Recipes.register(keyOf(key.id()), recipe);
                found.put(keyOf(key.id()), key.id());
            });
        }
        registered = Map.copyOf(found);
    }

    public void unregisterAll() {
        for (NamespacedKey key : registered.keySet()) {
            Recipes.unregister(key);
        }
        registered = Map.of();
    }

    public Optional<KeyId> keyOf(NamespacedKey recipe) {
        return Optional.ofNullable(registered.get(Objects.requireNonNull(recipe, "recipe")));
    }

    public Map<NamespacedKey, KeyId> registered() {
        return registered;
    }

    private Optional<Recipe> recipeOf(KeyDefinition key) {
        KeyCrafting crafting = key.crafting();
        if (!crafting.isCraftable()) {
            return Optional.empty();
        }
        try {
            ItemStack result = items.build(key, crafting.amount(), fallback);
            return Recipes.read(keyOf(key.id()), result, crafting.shapeless(), crafting.recipe());
        } catch (RuntimeException refused) {
            problems.accept("the key " + key.id().value() + " could not be made craftable: " + refused.getMessage());
            return Optional.empty();
        }
    }

    private NamespacedKey keyOf(KeyId id) {
        return new NamespacedKey(plugin, PREFIX + id.value().toLowerCase(Locale.ROOT));
    }
}
