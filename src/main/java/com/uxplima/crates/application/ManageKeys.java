package com.uxplima.crates.application;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.KeyBalances;
import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.application.port.KeyLedger;
import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.application.port.PhysicalKeys;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.crates.domain.key.KeyLedgerEntry;
import com.uxplima.crates.domain.key.KeyMovement;
import com.uxplima.crates.domain.reward.PendingReward;

public final class ManageKeys {

    private final KeyBalances balances;
    private final KeyLedger ledger;
    private final KeyCatalog catalog;
    private final PhysicalKeys physical;
    private final PendingRewards pending;
    private final Clock clock;

    public ManageKeys(
            KeyBalances balances,
            KeyLedger ledger,
            KeyCatalog catalog,
            PhysicalKeys physical,
            PendingRewards pending,
            Clock clock) {
        this.balances = Objects.requireNonNull(balances, "balances");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.physical = Objects.requireNonNull(physical, "physical");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public int give(UUID player, KeyId key, int amount, String source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        if (amount < 1) {
            throw new IllegalArgumentException("a grant is at least one key, got: " + amount);
        }
        int now = balances.add(player, key, amount);
        ledger.record(new KeyLedgerEntry(player, key, amount, KeyMovement.GRANT, source, clock.instant()));
        return now;
    }

    public boolean take(UUID player, KeyId key, int amount, String source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        if (amount < 1) {
            throw new IllegalArgumentException("a spend is at least one key, got: " + amount);
        }
        if (!balances.take(player, key, amount)) {
            return false;
        }
        ledger.record(new KeyLedgerEntry(player, key, -amount, KeyMovement.SPEND, source, clock.instant()));
        return true;
    }

    public void set(UUID player, KeyId key, int amount, String source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        if (amount < 0) {
            throw new IllegalArgumentException("a balance is never negative, got: " + amount);
        }
        int before = balances.balance(player, key);
        balances.set(player, key, amount);
        ledger.record(new KeyLedgerEntry(player, key, amount - before, KeyMovement.RESET, source, clock.instant()));
    }

    public boolean transfer(UUID from, UUID to, KeyId key, int amount, String source) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(key, "key");
        if (amount < 1 || !balances.take(from, key, amount)) {
            return false;
        }
        Instant at = clock.instant();
        ledger.record(new KeyLedgerEntry(from, key, -amount, KeyMovement.TRANSFER, source, at));
        balances.add(to, key, amount);
        ledger.record(new KeyLedgerEntry(to, key, amount, KeyMovement.TRANSFER, source, at));
        return true;
    }

    public int giveItem(UUID player, KeyId key, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        int leftOver = physical.give(player, key, amount);
        if (leftOver > 0) {
            catalog.find(key).ifPresent(definition -> writePending(player, definition, leftOver));
        }
        return leftOver;
    }

    public void holdBack(UUID player, KeyId key, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        if (amount < 1) {
            return;
        }
        catalog.find(key).ifPresent(definition -> writePending(player, definition, amount));
    }

    public Map<KeyId, Integer> balancesOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return balances.all(player);
    }

    public List<KeyLedgerEntry> ledgerOf(UUID player, int limit) {
        Objects.requireNonNull(player, "player");
        return ledger.of(player, limit);
    }

    public Optional<KeyDefinition> definition(KeyId key) {
        return catalog.find(key);
    }

    public List<KeyDefinition> definitions() {
        return catalog.all();
    }

    private void writePending(UUID player, KeyDefinition key, int amount) {
        pending.add(new PendingReward(
                PendingReward.UNSAVED,
                player,
                Optional.empty(),
                Optional.empty(),
                key.name(),
                stacksOf(key.item(), amount),
                List.of(),
                clock.instant()));
    }

    private static List<ItemSpec> stacksOf(ItemSpec item, int amount) {
        List<ItemSpec> stacks = new ArrayList<>();
        int left = amount;
        while (left > 0) {
            int size = Math.min(64, left);
            stacks.add(new ItemSpec(
                    item.material(),
                    size,
                    item.name(),
                    item.lore(),
                    item.glow(),
                    item.customModelData(),
                    item.itemModel()));
            left -= size;
        }
        return List.copyOf(stacks);
    }
}
