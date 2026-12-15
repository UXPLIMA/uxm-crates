package com.uxplima.crates.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.crates.application.port.RerollPurse;
import com.uxplima.crates.domain.reroll.RerollPrice;
import com.uxplima.uxmlib.menu.eval.Expressions;
import org.slf4j.Logger;

public final class WalletRerollPurse implements RerollPurse {

    private static final String NUMBER = "reroll";

    private final Server server;
    private final CratesWallet wallet;
    private final Logger logger;

    public WalletRerollPurse(Server server, CratesWallet wallet, Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public boolean pay(UUID player, RerollPrice price, int rerollNumber) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(price, "price");
        if (price.isFree() || rerollNumber < 1) {
            return false;
        }
        Player online = server.getPlayer(player);
        if (online == null) {
            return false;
        }
        double amount = amountOf(price, rerollNumber);
        if (amount <= 0) {
            return amount == 0;
        }
        return wallet.withdraw(online, price.currency(), amount);
    }

    private double amountOf(RerollPrice price, int rerollNumber) {
        try {
            return Expressions.evaluateNumber(price.amount(), Map.of(NUMBER, (double) rerollNumber));
        } catch (com.uxplima.uxmlib.menu.eval.ExpressionException | RuntimeException unreadable) {
            logger.warn("The reroll price '{}' could not be read, so nothing was charged.", price.amount(), unreadable);
            return -1;
        }
    }
}
