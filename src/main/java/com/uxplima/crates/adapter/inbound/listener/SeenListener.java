package com.uxplima.crates.adapter.inbound.listener;

import java.time.Clock;
import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.crates.application.port.PlayerActivity;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class SeenListener implements Listener {

    private final PlayerActivity activity;
    private final Scheduler scheduler;
    private final Clock clock;

    public SeenListener(PlayerActivity activity, Scheduler scheduler, Clock clock) {
        this.activity = Objects.requireNonNull(activity, "activity");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJoin(PlayerJoinEvent event) {
        record(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        record(event.getPlayer().getUniqueId());
    }

    private void record(java.util.UUID player) {
        scheduler.async(() -> activity.seen(player, clock.instant()));
    }
}
