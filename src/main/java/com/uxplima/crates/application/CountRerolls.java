package com.uxplima.crates.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.application.port.Permissions;
import com.uxplima.crates.application.port.RerollGrants;
import com.uxplima.crates.application.port.RerollPurse;
import com.uxplima.crates.domain.reroll.RerollLadder;
import com.uxplima.crates.domain.reroll.RerollPrice;

public final class CountRerolls {

    private final RerollGrants grants;
    private final Permissions permissions;
    private final RerollPurse purse;

    public CountRerolls(RerollGrants grants, Permissions permissions) {
        this(grants, permissions, (player, price, number) -> false);
    }

    public CountRerolls(RerollGrants grants, Permissions permissions, RerollPurse purse) {
        this.grants = Objects.requireNonNull(grants, "grants");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.purse = Objects.requireNonNull(purse, "purse");
    }

    public int available(UUID player, RerollLadder ladder) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ladder, "ladder");
        return ladder.amountFor(node -> permissions.has(player, node)) + grants.of(player);
    }

    public boolean use(UUID player, RerollLadder ladder, int usedThisOpening) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ladder, "ladder");
        return use(player, ladder, usedThisOpening, RerollPrice.free());
    }

    public boolean use(UUID player, RerollLadder ladder, int usedThisOpening, RerollPrice price) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ladder, "ladder");
        Objects.requireNonNull(price, "price");
        int fromRank = ladder.amountFor(node -> permissions.has(player, node));
        if (usedThisOpening < fromRank) {
            return true;
        }
        if (grants.takeOne(player)) {
            return true;
        }
        int bought = Math.max(0, usedThisOpening - fromRank);
        return price.allows(bought) && purse.pay(player, price, bought + 1);
    }

    public int grant(UUID player, int amount) {
        Objects.requireNonNull(player, "player");
        if (amount < 1) {
            throw new IllegalArgumentException("a reroll grant is at least one, got: " + amount);
        }
        return grants.add(player, amount);
    }
}
