package com.uxplima.crates.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.inbound.CrateAdministration;
import com.uxplima.crates.adapter.inbound.CrateFlow;
import com.uxplima.crates.adapter.inbound.gui.CrateWindows;
import com.uxplima.crates.adapter.inbound.gui.InfoWindows;
import com.uxplima.crates.adapter.inbound.gui.PreviewWindow;
import com.uxplima.crates.adapter.inbound.gui.RewardWindows;
import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.application.BulkOpen;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.milestone.MilestoneScope;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = CratesCommand.KEY, fallbackName = "crates", description = "Open a crate")
public final class CratesCommand {

    public static final String KEY = "crates";

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("uxmCrates");

    private final CrateWindows list;
    private final PreviewWindow preview;
    private final RewardWindows rewards;
    private final InfoWindows info;
    private final CrateFlow flow;
    private final BulkOpen bulk;
    private final PluginSettings settings;
    private final CrateAdministration administration;
    private final Scheduler scheduler;

    public CratesCommand(
            CrateWindows list,
            PreviewWindow preview,
            RewardWindows rewards,
            InfoWindows info,
            CrateFlow flow,
            BulkOpen bulk,
            PluginSettings settings,
            CrateAdministration administration,
            Scheduler scheduler) {
        this.list = Objects.requireNonNull(list, "list");
        this.preview = Objects.requireNonNull(preview, "preview");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.info = Objects.requireNonNull(info, "info");
        this.flow = Objects.requireNonNull(flow, "flow");
        this.bulk = Objects.requireNonNull(bulk, "bulk");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.administration = Objects.requireNonNull(administration, "administration");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @PlayerOnly
    public void root(Sender sender) {
        list.open(player(sender));
    }

    @FromConfig(value = "open", fallbackName = "open", description = "Open a crate")
    @PlayerOnly
    public void open(Sender sender, @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        Player player = player(sender);
        flow.open(player, OpenCrate.Request.byCommand(player.getUniqueId(), new CrateId(crate)), Optional.empty());
    }

    @FromConfig(value = "preview", fallbackName = "preview", description = "Look inside a crate, which costs nothing")
    @PlayerOnly
    public void preview(Sender sender, @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        preview.open(player(sender), new CrateId(crate));
    }

    @FromConfig(value = "keys", fallbackName = "keys", description = "See the keys you hold")
    @PlayerOnly
    public void keys(Sender sender) {
        rewards.openKeys(player(sender));
    }

    @FromConfig(value = "send", fallbackName = "send", description = "Send keys to another player")
    @PlayerOnly
    public void send(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("key") @SuggestUsing(KeySuggestions.KEY) String key,
            @Arg("amount") int amount) {
        administration.sendKey(sender.bukkit(), player, key, amount);
    }

    @FromConfig(value = "claim", fallbackName = "claim", description = "Take what is waiting for you")
    @PlayerOnly
    public void claim(Sender sender) {
        rewards.openPending(player(sender));
    }

    @FromConfig(value = "massopen", fallbackName = "massopen", description = "Open every key you hold at once")
    @PlayerOnly
    public void massOpen(Sender sender, @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        Player player = player(sender);
        int cap = settings.current().opening().bulkCap();
        scheduler.async(() -> {
            BulkOpen.Summary summary;
            try {
                summary = bulk.run(player.getUniqueId(), new CrateId(crate), cap);
            } catch (RuntimeException failed) {
                LOG.error("A mass opening of {} for {} failed", crate, player.getName(), failed);
                return;
            }
            scheduler.entity(player, () -> {
                try {
                    show(player, summary);
                    flow.announceBulk(player, summary);
                } catch (RuntimeException failed) {
                    LOG.error(
                            "The summary of a mass opening of {} for {} could not be shown",
                            crate,
                            player.getName(),
                            failed);
                }
            });
        });
    }

    private void show(Player player, BulkOpen.Summary summary) {
        if (summary.isEmpty()) {
            summary.refusal().ifPresent(refused -> flow.refuse(player, refused, summary.crate()));
            return;
        }
        rewards.openBulk(player, summary);
    }

    @FromConfig(value = "cost", fallbackName = "cost", description = "See what a crate costs")
    @PlayerOnly
    public void cost(Sender sender, @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        info.openCost(player(sender), new CrateId(crate));
    }

    @FromConfig(
            value = "milestones",
            fallbackName = "milestones",
            description = "See where you stand on the milestones")
    @PlayerOnly
    public void milestones(
            Sender sender, @Arg(value = "crate", optional = true) @SuggestUsing(CrateSuggestions.KEY) String crate) {
        info.openMilestones(player(sender), scopeOf(crate));
    }

    private static MilestoneScope scopeOf(String crate) {
        return crate.isBlank() ? MilestoneScope.everyCrate() : MilestoneScope.ofCrate(new CrateId(crate.trim()));
    }

    private static Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
