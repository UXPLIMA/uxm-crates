package com.uxplima.crates.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.inbound.TimeText;
import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.GrantMilestones;
import com.uxplima.crates.application.ReadMilestones;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CostGateway;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.OpeningLog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.log.OpeningRecord;
import com.uxplima.crates.domain.milestone.MilestoneScope;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class InfoWindows {

    public static final String COST_MENU = "cost";

    public static final String MILESTONES_MENU = "milestones";
    public static final String LOG_MENU = "log";

    public static final int ROWS = 6;

    private static final String SOURCE_COST = "crates:cost";
    private static final String SOURCE_MILESTONES = "crates:milestones";
    private static final String SOURCE_LOG = "crates:log";
    private static final String ACTION_CLAIM_MILESTONE = "crates:milestone-claim";
    private static final String PLACEHOLDER_COST_LINE = "cost_line";
    private static final String PLACEHOLDER_COST_TILE = "tile_cost";
    private static final String PLACEHOLDER_MILESTONE_NAME = "milestone_name";
    private static final String PLACEHOLDER_MILESTONE_AT = "milestone_at";
    private static final String PLACEHOLDER_MILESTONE_TILE = "tile_milestone";
    private static final String PLACEHOLDER_LOG_PLAYER = "log_player";
    private static final String PLACEHOLDER_LOG_TILE = "tile_log";

    public record CostLine(String written, boolean payable) {}

    public record CostView(Crate crate, List<CostLine> lines) {}

    public record MilestoneView(MilestoneScope scope, List<ReadMilestones.Progress> rows) {

        public MilestoneView {
            Objects.requireNonNull(scope, "scope");
            rows = List.copyOf(rows);
        }
    }

    public record LogView(String filter, List<OpeningRecord> rows) {}

    private final Server server;
    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final CrateCatalog crates;
    private final CostGateway costs;
    private final ReadMilestones milestones;
    private final GrantMilestones grants;
    private final OpeningLog log;
    private final PluginSettings settings;
    private final Scheduler scheduler;
    private final Logger logger;

    public InfoWindows(
            MenuBindings bindings,
            Server server,
            Windows windows,
            Messages messages,
            Styler styler,
            CrateCatalog crates,
            CostGateway costs,
            ReadMilestones milestones,
            GrantMilestones grants,
            OpeningLog log,
            PluginSettings settings,
            Scheduler scheduler,
            Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.costs = Objects.requireNonNull(costs, "costs");
        this.milestones = Objects.requireNonNull(milestones, "milestones");
        this.grants = Objects.requireNonNull(grants, "grants");
        this.log = Objects.requireNonNull(log, "log");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_COST, context -> context.subject(CostView.class).lines());
        bindings.list(
                SOURCE_MILESTONES,
                context -> context.subject(MilestoneView.class).rows());
        bindings.list(SOURCE_LOG, context -> context.subject(LogView.class).rows());
        bindings.action(ACTION_CLAIM_MILESTONE, this::claimMilestone);
        bindings.placeholder(
                PLACEHOLDER_COST_LINE, context -> context.entry(CostLine.class).written());
        bindings.placeholder(PLACEHOLDER_COST_TILE, this::costTile);
        bindings.placeholder(PLACEHOLDER_MILESTONE_NAME, this::milestoneName);
        bindings.placeholder(
                PLACEHOLDER_MILESTONE_AT,
                context -> String.valueOf(
                        context.entry(ReadMilestones.Progress.class).milestone().openings()));
        bindings.placeholder(PLACEHOLDER_MILESTONE_TILE, this::milestoneTile);
        bindings.placeholder(
                PLACEHOLDER_LOG_PLAYER,
                context -> nameOf(context.entry(OpeningRecord.class).player()));
        bindings.placeholder(PLACEHOLDER_LOG_TILE, this::logTile);
    }

    public void openCost(Player player, CrateId crate) {
        Objects.requireNonNull(player, "player");
        Optional<Crate> found = crates.find(crate);
        if (found.isEmpty()) {
            messages.send(player, Keys.CRATE_UNKNOWN, Text.placeholder("crate", crate.value()));
            return;
        }
        List<CostLine> lines = new ArrayList<>();
        for (String line : found.get().cost()) {
            lines.add(new CostLine(
                    costs.describe(player.getUniqueId(), line), costs.canPay(player.getUniqueId(), List.of(line))));
        }
        windows.open(player, COST_MENU, new CostView(found.get(), lines));
    }

    public void openMilestones(Player player, MilestoneScope scope) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        read(
                player,
                MILESTONES_MENU,
                () -> new MilestoneView(
                        scope,
                        milestones.of(
                                player.getUniqueId(),
                                scope,
                                settings.current().milestones().of(scope))));
    }

    public void openLog(Player player, OpeningLog.Filter filter, String written) {
        Objects.requireNonNull(player, "player");
        read(player, LOG_MENU, () -> new LogView(written, log.query(filter)));
    }

    private void read(Player player, String menu, java.util.function.Supplier<Object> subject) {
        scheduler.async(() -> {
            Object snapshot;
            try {
                snapshot = subject.get();
            } catch (RuntimeException unreadable) {
                logger.warn("Cannot read the window {} for {}", menu, player.getName(), unreadable);
                scheduler.entity(player, () -> messages.send(player, Keys.MENU_UNAVAILABLE));
                return;
            }
            scheduler.entity(player, () -> windows.open(player, menu, snapshot));
        });
    }

    private void claimMilestone(MenuActionContext context) {
        Player player = context.player();
        ReadMilestones.Progress progress = context.entry(ReadMilestones.Progress.class);
        MilestoneScope scope = context.subject(MilestoneView.class).scope();
        UUID id = player.getUniqueId();
        if (!progress.claimable()) {
            messages.send(player, Keys.MILESTONE_NOT_READY);
            return;
        }
        scheduler.async(() -> {
            boolean taken = grants.take(id, scope, progress.milestone()).isPresent();
            scheduler.entity(player, () -> {
                messages.send(
                        player,
                        taken ? Keys.MILESTONE_CLAIMED : Keys.MILESTONE_NOT_READY,
                        Text.placeholder(
                                "openings", String.valueOf(progress.milestone().openings())));
                openMilestones(player, scope);
            });
        });
    }

    private String costTile(MenuContext context) {
        Player viewer = context.viewer();
        CostLine line = context.entry(CostLine.class);
        return Tooltips.of(
                styler.theme(),
                Texts.line(styler, line.written(), messages.localeOf(viewer)),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_COST_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_COST_DESCRIPTION))
                        .action(messages.render(
                                viewer, line.payable() ? Keys.MENU_COST_AVAILABLE : Keys.MENU_COST_UNAVAILABLE))
                        .build(),
                "money");
    }

    private String milestoneName(MenuContext context) {
        Locale locale = messages.localeOf(context.viewer());
        return Tooltips.line(Texts.of(
                styler, context.entry(ReadMilestones.Progress.class).milestone().name(), locale));
    }

    private String milestoneTile(MenuContext context) {
        Player viewer = context.viewer();
        ReadMilestones.Progress progress = context.entry(ReadMilestones.Progress.class);
        Keys action = progress.claimable()
                ? Keys.MENU_MILESTONE_ACTION_CLAIM
                : progress.claimed() ? Keys.MENU_MILESTONE_ACTION_CLAIMED : Keys.MENU_MILESTONE_ACTION_WAITING;
        return Tooltips.of(
                styler.theme(),
                Texts.of(styler, progress.milestone().name(), messages.localeOf(viewer)),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_MILESTONE_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_MILESTONE_DESCRIPTION))
                        .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                        .row(
                                messages.render(viewer, Keys.MENU_MILESTONE_PROGRESS_LABEL),
                                Text.mini(progress.openings() + " / "
                                        + progress.milestone().openings()))
                        .row(
                                messages.render(viewer, Keys.MENU_MILESTONE_SCOPE_LABEL),
                                scopeName(
                                        viewer,
                                        context.subject(MilestoneView.class).scope()))
                        .action(messages.render(viewer, action))
                        .build(),
                context);
    }

    private net.kyori.adventure.text.Component scopeName(Player viewer, MilestoneScope scope) {
        Optional<CrateId> crate = scope.crate();
        if (crate.isEmpty()) {
            return messages.render(viewer, Keys.MENU_MILESTONE_SCOPE_EVERY_CRATE);
        }
        Locale locale = messages.localeOf(viewer);
        return messages.render(
                viewer,
                Keys.MENU_MILESTONE_SCOPE_CRATE,
                Text.component(
                        "crate",
                        crates.find(crate.get())
                                .map(found -> Texts.of(styler, found.name(), locale))
                                .orElseGet(() -> Text.mini(crate.get().value()))));
    }

    private String logTile(MenuContext context) {
        Player viewer = context.viewer();
        OpeningRecord row = context.entry(OpeningRecord.class);
        Locale locale = messages.localeOf(viewer);
        int decimals = settings.current().odds().decimals();
        return Tooltips.of(
                styler.theme(),
                net.kyori.adventure.text.Component.text(nameOf(row.player())),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_LOG_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_LOG_DESCRIPTION))
                        .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                        .row(messages.render(viewer, Keys.MENU_LOG_CRATE_LABEL), crateName(row.crate(), locale))
                        .row(messages.render(viewer, Keys.MENU_LOG_REWARD_LABEL), rewardName(row, locale))
                        .row(
                                messages.render(viewer, Keys.MENU_LOG_CHANCE_LABEL),
                                messages.render(
                                        viewer,
                                        Keys.MENU_REWARD_CHANCE_VALUE,
                                        Text.placeholder("chance", percentage(row.chance(), decimals))))
                        .row(
                                messages.render(viewer, Keys.MENU_LOG_WHEN_LABEL),
                                TimeText.since(messages, viewer, row.at()))
                        .build(),
                context);
    }

    private net.kyori.adventure.text.Component crateName(CrateId crate, Locale locale) {
        return crates.find(crate)
                .map(found -> Texts.of(styler, found.name(), locale))
                .orElseGet(() -> Text.mini(crate.value()));
    }

    private net.kyori.adventure.text.Component rewardName(OpeningRecord row, Locale locale) {
        return crates.find(row.crate())
                .flatMap(crate -> crate.rewards().reward(row.reward()))
                .map(reward -> Texts.of(styler, reward.display().name(), locale))
                .orElseGet(() -> Text.mini(row.reward().value()));
    }

    private String nameOf(UUID player) {
        String name = server.getOfflinePlayer(player).getName();
        return name == null ? player.toString() : name;
    }

    private static String percentage(double chance, int decimals) {
        return String.format(Locale.ROOT, "%." + Math.max(0, decimals) + "f", chance * 100);
    }
}
