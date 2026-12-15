package com.uxplima.crates.adapter.outbound;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.application.port.PhysicalKeys;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyDefinition;

public final class BukkitPhysicalKeys implements PhysicalKeys {

    private final Server server;
    private final KeyItems items;
    private final KeyCatalog catalog;
    private final Function<Player, Locale> languageOf;

    public BukkitPhysicalKeys(Server server, KeyItems items, KeyCatalog catalog, Function<Player, Locale> languageOf) {
        this.languageOf = Objects.requireNonNull(languageOf, "languageOf");
        this.server = Objects.requireNonNull(server, "server");
        this.items = Objects.requireNonNull(items, "items");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public int count(UUID player, KeyId key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        Player online = server.getPlayer(player);
        if (online == null) {
            return 0;
        }
        int held = 0;
        for (ItemStack stack : online.getInventory().getStorageContents()) {
            if (isKey(stack, key)) {
                held += stack.getAmount();
            }
        }
        return held;
    }

    @Override
    public boolean take(UUID player, KeyId key, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        Player online = server.getPlayer(player);
        if (online == null || amount < 1 || count(player, key) < amount) {
            return false;
        }
        int left = amount;
        ItemStack[] storage = online.getInventory().getStorageContents();
        for (int slot = 0; slot < storage.length && left > 0; slot++) {
            ItemStack stack = storage[slot];
            if (!isKey(stack, key)) {
                continue;
            }
            int taken = Math.min(left, stack.getAmount());
            left -= taken;
            stack.setAmount(stack.getAmount() - taken);
            online.getInventory().setItem(slot, stack.getAmount() > 0 ? stack : null);
        }
        return true;
    }

    @Override
    public int give(UUID player, KeyId key, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        Player online = server.getPlayer(player);
        Optional<KeyDefinition> definition = catalog.find(key);
        if (online == null || definition.isEmpty() || amount < 1) {
            return amount;
        }
        int left = amount;
        while (left > 0) {
            int stackSize = Math.min(64, left);
            ItemStack stack = items.build(definition.get(), stackSize, languageOf.apply(online));
            Map<Integer, ItemStack> rejected = online.getInventory().addItem(stack);
            if (!rejected.isEmpty()) {
                return left
                        - stackSize
                        + rejected.values().stream()
                                .mapToInt(ItemStack::getAmount)
                                .sum();
            }
            left -= stackSize;
        }
        return 0;
    }

    private boolean isKey(ItemStack stack, KeyId key) {
        return stack != null && !stack.getType().isAir() && items.keyOf(stack).equals(Optional.of(key));
    }
}
