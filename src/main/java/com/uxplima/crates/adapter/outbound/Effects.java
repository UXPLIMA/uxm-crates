package com.uxplima.crates.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class Effects {

    private final Server server;
    private final Messages messages;
    private final Scheduler scheduler;
    private final CratesWallet wallet;
    private final Logger logger;
    private final Styler styler;

    public Effects(
            Server server, Scheduler scheduler, CratesWallet wallet, Logger logger, Messages messages, Styler styler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    public void run(Player player, List<String> lines) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lines, "lines");
        if (lines.isEmpty()) {
            return;
        }
        try {
            ActionList.parse(lines).run(context(player));
        } catch (RuntimeException unreadable) {
            logger.warn("An effect list could not be run for {}", player.getName(), unreadable);
        }
    }

    public void runForAll(List<String> lines) {
        Objects.requireNonNull(lines, "lines");
        if (lines.isEmpty()) {
            return;
        }
        try {
            ActionList.parse(lines).run(serverContext());
        } catch (RuntimeException unreadable) {
            logger.warn("An effect list could not be said to the server", unreadable);
        }
    }

    private ActionContext serverContext() {
        Audience everybody = Audience.audience(server.getOnlinePlayers());
        return ActionContext.builder(Operands.standard())
                .style(line -> styler.tokens(line, messages.localeOf(server.getConsoleSender())))
                .words(path -> MiniMessage.miniMessage()
                        .serialize(messages.render(server.getConsoleSender(), MessageKey.of(path, path))))
                .perReader(
                        (reader, path) ->
                                MiniMessage.miniMessage().serialize(messages.render(reader, MessageKey.of(path, path))),
                        (reader, line) -> styler.tokens(line, messages.localeOf(reader)))
                .target(everybody)
                .broadcast(everybody)
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .later((delay, what) -> scheduler.globalLater(delay, what))
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .build();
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
                .broadcast(Audience.audience(server.getOnlinePlayers()))
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .later(takesTheBarDown(player))
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((shownTo, shownBar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
