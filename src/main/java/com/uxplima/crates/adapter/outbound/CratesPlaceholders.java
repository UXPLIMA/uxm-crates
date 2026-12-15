package com.uxplima.crates.adapter.outbound;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;

import com.uxplima.crates.application.ReadMilestones;
import com.uxplima.crates.application.ReadOdds;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.milestone.MilestoneScope;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import org.jspecify.annotations.Nullable;

public final class CratesPlaceholders implements PlaceholderProvider {

    public static final String IDENTIFIER = "uxmcrates";

    private static final String NOTHING = "";
    private static final String KEYS = "keys_";
    private static final String VIRTUAL_KEYS = "virtual_keys_";
    private static final String OPENED = "opened_";
    private static final String COOLDOWN = "cooldown_";
    private static final String COOLDOWN_SECONDS = "cooldown_seconds_";
    private static final String MILESTONE = "milestone_";
    private static final String LAST_WINNER = "last_winner_";
    private static final String LAST_REWARD = "last_reward_";
    private static final String CHANCE = "chance_";

    private final PlayerTotals totals;
    private final LastWinners winners;
    private final ReadOdds odds;
    private final ReadMilestones milestones;
    private final PluginSettings settings;
    private final CrateCatalog crates;

    private final java.time.Clock clock;

    private final @Nullable BoardAnswers boards;

    public CratesPlaceholders(
            java.time.Clock clock,
            PlayerTotals totals,
            LastWinners winners,
            ReadOdds odds,
            ReadMilestones milestones,
            PluginSettings settings,
            CrateCatalog crates,
            @Nullable BoardAnswers boards) {
        this.totals = Objects.requireNonNull(totals, "totals");
        this.winners = Objects.requireNonNull(winners, "winners");
        this.odds = Objects.requireNonNull(odds, "odds");
        this.milestones = Objects.requireNonNull(milestones, "milestones");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.boards = boards;
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String parameter) {
        BoardAnswers board = boards;
        String lower = parameter.toLowerCase(Locale.ROOT);
        if (board != null && board.handles(lower)) {
            return player == null
                    ? board.answer(null, null, lower)
                    : board.answer(player.getUniqueId(), player.getName(), lower);
        }
        if (player == null) {
            return null;
        }
        UUID id = player.getUniqueId();
        String asked = parameter.toLowerCase(Locale.ROOT);
        PlayerTotals.Snapshot snapshot = totals.of(id);
        return switch (asked) {
            case "keys_total" -> String.valueOf(snapshot.totalKeys());
            case "opened_total" -> String.valueOf(snapshot.totalOpenings());
            case "pending" -> String.valueOf(snapshot.pending());
            case "rerolls" -> String.valueOf(snapshot.rerolls());
            case "milestone" -> milestoneOf(id, MilestoneScope.everyCrate());
            default -> withArgument(id, asked, snapshot);
        };
    }

    private @Nullable String withArgument(UUID player, String asked, PlayerTotals.Snapshot snapshot) {
        if (asked.startsWith(COOLDOWN_SECONDS)) {
            return waiting(snapshot, asked.substring(COOLDOWN_SECONDS.length()))
                    .map(left -> String.valueOf(left.toSeconds()))
                    .orElse("0");
        }
        if (asked.startsWith(COOLDOWN)) {
            return waiting(snapshot, asked.substring(COOLDOWN.length()))
                    .map(Durations::format)
                    .orElse(NOTHING);
        }
        if (asked.startsWith(VIRTUAL_KEYS)) {
            return String.valueOf(snapshot.keys().getOrDefault(new KeyId(asked.substring(VIRTUAL_KEYS.length())), 0));
        }
        if (asked.startsWith(KEYS)) {
            return keysOf(snapshot, asked.substring(KEYS.length()));
        }
        if (asked.startsWith(OPENED)) {
            return String.valueOf(snapshot.openings().getOrDefault(new CrateId(asked.substring(OPENED.length())), 0L));
        }
        if (asked.startsWith(MILESTONE)) {
            return milestoneOf(player, MilestoneScope.ofCrate(new CrateId(asked.substring(MILESTONE.length()))));
        }
        if (asked.startsWith(LAST_WINNER)) {
            return winners.of(new CrateId(asked.substring(LAST_WINNER.length())))
                    .map(LastWinners.Win::player)
                    .orElse(NOTHING);
        }
        if (asked.startsWith(LAST_REWARD)) {
            return winners.of(new CrateId(asked.substring(LAST_REWARD.length())))
                    .map(LastWinners.Win::reward)
                    .orElse(NOTHING);
        }
        if (asked.startsWith(CHANCE)) {
            return chanceOf(player, asked.substring(CHANCE.length()));
        }
        return null;
    }

    private String keysOf(PlayerTotals.Snapshot snapshot, String crate) {
        return crates.find(new CrateId(crate))
                .map(found ->
                        String.valueOf(snapshot.keys().getOrDefault(found.key().key(), 0)))
                .orElse("0");
    }

    private Optional<Duration> waiting(PlayerTotals.Snapshot snapshot, String crate) {
        return snapshot.waitOn(new CrateId(crate), clock.instant());
    }

    private String milestoneOf(UUID player, MilestoneScope scope) {
        return milestones
                .next(player, scope, settings.current().milestones().of(scope))
                .map(progress -> String.valueOf(progress.remaining()))
                .orElse("0");
    }

    private @Nullable String chanceOf(UUID player, String argument) {
        PluginSettings.OddsDisplay display = settings.current().odds();
        if (!display.shown()) {
            return NOTHING;
        }
        int at = argument.indexOf('_');
        while (at > 0) {
            CrateId crate = safeCrate(argument.substring(0, at));
            RewardId reward = safeReward(argument.substring(at + 1));
            if (crate != null && reward != null) {
                Optional<com.uxplima.crates.domain.draw.Odds> found = odds.chanceOf(player, crate, reward);
                if (found.isPresent()) {
                    return percentage(found.get().chance(), display.decimals());
                }
            }
            at = argument.indexOf('_', at + 1);
        }
        return null;
    }

    private static String percentage(double chance, int decimals) {
        return String.format(Locale.ROOT, "%." + Math.max(0, decimals) + "f", chance * 100);
    }

    private static @Nullable CrateId safeCrate(String value) {
        try {
            return new CrateId(value);
        } catch (IllegalArgumentException notAnId) {
            return null;
        }
    }

    private static @Nullable RewardId safeReward(String value) {
        try {
            return new RewardId(value);
        } catch (IllegalArgumentException notAnId) {
            return null;
        }
    }
}
