package com.uxplima.crates.adapter.outbound;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.crates.application.ManageKeys;
import com.uxplima.crates.application.port.KeyBalances;
import com.uxplima.crates.application.port.KeyPayment;
import com.uxplima.crates.application.port.PhysicalKeys;
import com.uxplima.crates.domain.key.KeyRequirement;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.slf4j.Logger;

public final class CrateKeyPayment implements KeyPayment {

    private static final long HOP_TIMEOUT_SECONDS = 5;

    private final Server server;
    private final Scheduler scheduler;
    private final PhysicalKeys physical;
    private final KeyBalances balances;
    private final ManageKeys ledger;
    private final Clock clock;
    private final Logger logger;

    public CrateKeyPayment(
            Server server,
            Scheduler scheduler,
            PhysicalKeys physical,
            KeyBalances balances,
            ManageKeys ledger,
            Clock clock,
            Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.physical = Objects.requireNonNull(physical, "physical");
        this.balances = Objects.requireNonNull(balances, "balances");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public int available(UUID player, KeyRequirement requirement) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(requirement, "requirement");
        int held = 0;
        if (requirement.kind().acceptsPhysical()) {
            held += onEntityThread(player, online -> physical.count(player, requirement.key()), 0);
        }
        if (requirement.kind().acceptsVirtual()) {
            held += balances.balance(player, requirement.key());
        }
        return held;
    }

    @Override
    public Optional<Spent> take(UUID player, KeyRequirement requirement, String source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(requirement, "requirement");
        Objects.requireNonNull(source, "source");
        if (!requirement.needed()) {
            return Optional.of(new Spent(player, requirement, 0, 0));
        }
        int wanted = requirement.amount();
        int fromItems = requirement.kind().acceptsPhysical() ? takeItems(player, requirement, wanted) : 0;
        int left = wanted - fromItems;
        if (left == 0) {
            return Optional.of(new Spent(player, requirement, fromItems, 0));
        }
        if (!requirement.kind().acceptsVirtual() || !ledger.take(player, requirement.key(), left, source)) {
            if (fromItems > 0) {
                giveBack(player, requirement, fromItems);
            }
            return Optional.empty();
        }
        return Optional.of(new Spent(player, requirement, fromItems, left));
    }

    @Override
    public void refund(Spent spent, String source) {
        Objects.requireNonNull(spent, "spent");
        Objects.requireNonNull(source, "source");
        if (spent.virtual() > 0) {
            ledger.give(spent.player(), spent.requirement().key(), spent.virtual(), source);
        }
        if (spent.physical() > 0) {
            giveBack(spent.player(), spent.requirement(), spent.physical());
        }
    }

    private int takeItems(UUID player, KeyRequirement requirement, int wanted) {
        return onEntityThread(
                player,
                online -> {
                    int held = physical.count(player, requirement.key());
                    int taking = Math.min(held, wanted);
                    return taking > 0 && physical.take(player, requirement.key(), taking) ? taking : 0;
                },
                0);
    }

    private void giveBack(UUID player, KeyRequirement requirement, int amount) {
        AtomicBoolean settled = new AtomicBoolean();
        boolean handed = onEntityThread(
                player,
                online -> {
                    if (!settled.compareAndSet(false, true)) {
                        return false;
                    }
                    ledger.giveItem(player, requirement.key(), amount);
                    return true;
                },
                false);
        if (!handed && settled.compareAndSet(false, true)) {
            ledger.holdBack(player, requirement.key(), amount);
        }
    }

    private <T> T onEntityThread(UUID player, java.util.function.Function<Player, T> work, T fallback) {
        Player online = server.getPlayer(player);
        if (online == null) {
            return fallback;
        }
        if (server.isOwnedByCurrentRegion(online)) {
            return work.apply(online);
        }
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.entity(online, () -> {
            try {
                answer.complete(work.apply(online));
            } catch (RuntimeException failed) {
                answer.completeExceptionally(failed);
            }
        });
        try {
            return answer.get(HOP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return fallback;
        } catch (ExecutionException | TimeoutException failed) {
            logger.warn("A key could not be moved for {} in time, so nothing was taken.", player, failed);
            return fallback;
        }
    }

    Clock clock() {
        return clock;
    }
}
