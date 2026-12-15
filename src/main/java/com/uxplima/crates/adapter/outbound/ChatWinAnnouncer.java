package com.uxplima.crates.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.WinAnnouncer;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class ChatWinAnnouncer implements WinAnnouncer {

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final CrateCatalog crates;
    private final PluginSettings settings;

    public ChatWinAnnouncer(
            Server server, Scheduler scheduler, Messages messages, CrateCatalog crates, PluginSettings settings) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public void announce(UUID player, CrateId crate, RewardId reward) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(reward, "reward");
        Player winner = server.getPlayer(player);
        if (winner == null) {
            return;
        }
        String name = winner.getName();
        String optOut = settings.current().broadcastOptOut();
        scheduler.global(() -> {
            for (Player reader : server.getOnlinePlayers()) {
                if (reader.hasPermission(optOut)) {
                    continue;
                }
                send(reader, name, crate, reward);
            }
        });
    }

    private void send(Player reader, String winner, CrateId crate, RewardId reward) {
        Optional<Crate> found = crates.find(crate);
        String crateName =
                found.map(one -> one.name().in(messages.localeOf(reader))).orElse(crate.value());
        String rewardName = found.flatMap(one -> one.rewards().reward(reward))
                .map(Reward::display)
                .map(display -> display.name().in(messages.localeOf(reader)))
                .orElse(reward.value());
        messages.send(
                reader,
                Keys.BROADCAST_WIN,
                Text.placeholder("player", winner),
                Text.placeholder("crate", crateName),
                Text.placeholder("reward", rewardName));
    }
}
