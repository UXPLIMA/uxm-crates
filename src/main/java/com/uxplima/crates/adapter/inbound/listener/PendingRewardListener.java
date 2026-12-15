package com.uxplima.crates.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.crates.adapter.inbound.gui.PreviewWindow;
import com.uxplima.crates.adapter.outbound.PlayerTotals;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class PendingRewardListener implements Listener {

    private static final Duration AFTER_JOIN = Duration.ofSeconds(2);

    private final PendingRewards pending;
    private final Messages messages;
    private final Scheduler scheduler;
    private final PreviewWindow preview;
    private final PlayerTotals totals;

    public PendingRewardListener(
            PendingRewards pending,
            Messages messages,
            Scheduler scheduler,
            PreviewWindow preview,
            PlayerTotals totals) {
        this.pending = Objects.requireNonNull(pending, "pending");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.preview = Objects.requireNonNull(preview, "preview");
        this.totals = Objects.requireNonNull(totals, "totals");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        scheduler.async(() -> totals.refresh(player.getUniqueId()));
        scheduler.asyncLater(AFTER_JOIN, () -> {
            int waiting = pending.count(player.getUniqueId());
            if (waiting < 1) {
                return;
            }
            scheduler.entity(
                    player,
                    () -> messages.send(
                            player, Keys.PENDING_ON_JOIN, Text.placeholder("count", String.valueOf(waiting))));
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        preview.forget(event.getPlayer().getUniqueId());
        totals.forget(event.getPlayer().getUniqueId());
    }
}
