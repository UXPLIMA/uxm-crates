package com.uxplima.crates.domain.reward;

import java.util.List;
import java.util.Objects;

import com.uxplima.crates.domain.ItemSpec;

public record RewardGrant(List<ItemSpec> items, List<String> commands, List<MoneyGrant> money) {

    public RewardGrant(List<ItemSpec> items, List<String> commands) {
        this(items, commands, List.of());
    }

    public RewardGrant {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(money, "money");
        items = List.copyOf(items);
        commands = List.copyOf(commands);
        money = List.copyOf(money);
    }

    public static RewardGrant nothing() {
        return new RewardGrant(List.of(), List.of(), List.of());
    }

    public boolean isEmpty() {
        return items.isEmpty() && commands.isEmpty() && money.isEmpty();
    }
}
