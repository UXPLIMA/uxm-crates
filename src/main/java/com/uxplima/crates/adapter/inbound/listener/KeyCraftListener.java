package com.uxplima.crates.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Recipe;

import com.uxplima.crates.adapter.outbound.KeyItems;
import com.uxplima.crates.adapter.outbound.KeyRecipes;
import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.uxmlib.text.message.Messages;

public final class KeyCraftListener implements Listener {

    private final KeyRecipes recipes;
    private final KeyCatalog keys;
    private final KeyItems items;
    private final Messages messages;

    public KeyCraftListener(KeyRecipes recipes, KeyCatalog keys, KeyItems items, Messages messages) {
        this.recipes = Objects.requireNonNull(recipes, "recipes");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.items = Objects.requireNonNull(items, "items");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepare(PrepareItemCraftEvent event) {
        ours(event.getRecipe())
                .ifPresent(key -> viewerOf(event.getViewers()).ifPresent(player -> {
                    if (key.crafting().allows(player::hasPermission)) {
                        event.getInventory()
                                .setResult(items.build(key, key.crafting().amount(), messages.localeOf(player)));
                    } else {
                        event.getInventory().setResult(null);
                    }
                }));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        ours(event.getRecipe()).ifPresent(key -> {
            if (event.getWhoClicked() instanceof Player player
                    && !key.crafting().allows(player::hasPermission)) {
                event.setCancelled(true);
            }
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        for (Map.Entry<NamespacedKey, KeyId> entry : recipes.registered().entrySet()) {
            boolean allowed = keys.find(entry.getValue())
                    .map(key -> key.crafting().allows(player::hasPermission))
                    .orElse(false);
            if (allowed) {
                player.discoverRecipe(entry.getKey());
            } else {
                player.undiscoverRecipe(entry.getKey());
            }
        }
    }

    private Optional<KeyDefinition> ours(Recipe recipe) {
        if (!(recipe instanceof Keyed keyed)) {
            return Optional.empty();
        }
        return recipes.keyOf(keyed.getKey()).flatMap(keys::find);
    }

    private static Optional<Player> viewerOf(java.util.List<HumanEntity> viewers) {
        Optional<Player> found = Optional.empty();
        for (HumanEntity viewer : viewers) {
            if (viewer instanceof Player player) {
                if (found.isPresent()) {
                    return Optional.empty();
                }
                found = Optional.of(player);
            }
        }
        return found;
    }
}
