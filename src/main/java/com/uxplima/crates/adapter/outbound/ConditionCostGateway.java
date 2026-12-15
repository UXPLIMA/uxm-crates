package com.uxplima.crates.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.crates.application.port.CostGateway;
import com.uxplima.uxmlib.condition.ConditionLines;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.CostAction;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class ConditionCostGateway implements CostGateway {

    private static final long HOP_TIMEOUT_SECONDS = 5;

    private final Server server;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Wallet wallet;
    private final Logger logger;
    private final Styler styler;

    public ConditionCostGateway(
            Server server, Scheduler scheduler, Wallet wallet, Logger logger, Messages messages, Styler styler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public boolean canPay(UUID player, List<String> cost) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(cost, "cost");
        if (cost.isEmpty()) {
            return true;
        }
        return withPlayer(player, online -> affordable(cost, online), false);
    }

    @Override
    public boolean take(UUID player, List<String> cost) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(cost, "cost");
        if (cost.isEmpty()) {
            return true;
        }
        return withPlayer(player, online -> charge(cost, online), false);
    }

    @Override
    public boolean meets(UUID player, List<String> requirements) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(requirements, "requirements");
        if (requirements.isEmpty()) {
            return true;
        }
        return withPlayer(player, online -> satisfies(requirements, online), false);
    }

    @Override
    public String describe(UUID player, String line) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(line, "line");
        return withPlayer(player, online -> written(line, online), line.trim());
    }

    private String written(String line, Player online) {
        try {
            List<CostAction> costs = ActionList.parse(List.of(line)).costActions();
            if (costs.isEmpty()) {
                return line.trim();
            }
            ActionContext context = context(online);
            List<String> parts = new ArrayList<>(costs.size());
            for (CostAction cost : costs) {
                parts.add(cost.describe(context));
            }
            return String.join(", ", parts);
        } catch (IllegalArgumentException unreadable) {
            logger.warn("A cost line could not be read, so it is shown as it was written: {}", line, unreadable);
            return line.trim();
        }
    }

    private boolean affordable(List<String> cost, Player online) {
        try {
            return ActionList.parse(cost).affordable(context(online));
        } catch (IllegalArgumentException unreadable) {
            logger.warn("A cost line could not be read, so nothing may be charged for it: {}", cost, unreadable);
            return false;
        }
    }

    private boolean charge(List<String> cost, Player online) {
        try {
            ActionList.parse(cost).run(context(online));
            return true;
        } catch (ActionCostException unaffordable) {
            return false;
        } catch (IllegalArgumentException unreadable) {
            logger.warn("A cost line could not be read, so nothing was charged: {}", cost, unreadable);
            return false;
        }
    }

    private boolean satisfies(List<String> requirements, Player online) {
        ConditionRequest request = ConditionRequest.builder(Operands.standard())
                .player(online)
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .build();
        for (String line : requirements) {
            try {
                if (!ConditionLines.read(line).test(request)) {
                    return false;
                }
            } catch (IllegalArgumentException unreadable) {
                logger.warn("A requirement line could not be read, so it refuses: {}", line, unreadable);
                return false;
            }
        }
        return true;
    }

    private ActionContext context(Player player) {
        return ActionContext.builder(Operands.standard())
                .style(line -> styler.tokens(line, messages.localeOf(player)))
                .words(path -> MiniMessage.miniMessage().serialize(messages.render(player, MessageKey.of(path, path))))
                .perReader(
                        (reader, path) ->
                                MiniMessage.miniMessage().serialize(messages.render(reader, MessageKey.of(path, path))),
                        (reader, line) -> styler.tokens(line, messages.localeOf(reader)))
                .player(player)
                .target(player)
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .later(takesTheBarDown(player))
                .broadcast(Audience.audience(server.getOnlinePlayers()))
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((shownTo, shownBar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .build();
    }

    private <T> T withPlayer(UUID player, Function<Player, T> work, T fallback) {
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
        return waitFor(answer, player, fallback);
    }

    private <T> T waitFor(CompletableFuture<T> answer, UUID player, T fallback) {
        try {
            return answer.get(HOP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return fallback;
        } catch (ExecutionException | TimeoutException failed) {
            logger.warn("A cost could not be settled for {} in time, so nothing was charged.", player, failed);
            return fallback;
        }
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
