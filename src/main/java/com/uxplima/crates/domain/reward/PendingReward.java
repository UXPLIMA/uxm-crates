package com.uxplima.crates.domain.reward;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.RewardId;

public record PendingReward(
        long id,
        UUID player,
        Optional<CrateId> crate,
        Optional<RewardId> reward,
        Localised name,
        List<ItemSpec> items,
        List<String> commands,
        List<MoneyGrant> money,
        Instant decidedAt) {

    public PendingReward(
            long id,
            UUID player,
            Optional<CrateId> crate,
            Optional<RewardId> reward,
            Localised name,
            List<ItemSpec> items,
            List<String> commands,
            Instant decidedAt) {
        this(id, player, crate, reward, name, items, commands, List.of(), decidedAt);
    }

    public static final long UNSAVED = 0;

    public PendingReward {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(money, "money");
        Objects.requireNonNull(decidedAt, "decidedAt");
        items = List.copyOf(items);
        commands = List.copyOf(commands);
        money = List.copyOf(money);
        if (id < UNSAVED) {
            throw new IllegalArgumentException("a pending reward id is never negative, got: " + id);
        }
    }

    public PendingReward withId(long saved) {
        return new PendingReward(saved, player, crate, reward, name, items, commands, money, decidedAt);
    }

    public boolean isEmpty() {
        return items.isEmpty() && commands.isEmpty();
    }
}
