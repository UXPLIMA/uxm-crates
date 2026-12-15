package com.uxplima.crates.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.inbound.TimeText;
import com.uxplima.crates.adapter.outbound.Effects;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.BulkOpen;
import com.uxplima.crates.application.DeliverRewards;
import com.uxplima.crates.application.ManageKeys;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.crates.domain.reward.PendingReward;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class RewardWindows {

    public static final String KEYS_MENU = "keys";

    public static final String PENDING_MENU = "pending";
    public static final String BULK_MENU = "bulk";

    public static final int ROWS = 6;

    private static final String SOURCE_KEYS = "crates:keys";
    private static final String SOURCE_PENDING = "crates:pending";
    private static final String SOURCE_RESULTS = "crates:results";
    private static final String ACTION_CLAIM = "crates:claim";

    private static final String ACTION_KEYS = "crates:open-keys";

    private static final String ACTION_PENDING = "crates:open-pending";

    private static final String ACTION_KEY_LEFT = "crates:key-left";

    private static final String ACTION_KEY_RIGHT = "crates:key-right";
    private static final String PLACEHOLDER_KEY_NAME = "key_name";
    private static final String PLACEHOLDER_KEY_ICON = "key_icon";
    private static final String PLACEHOLDER_KEY_TILE = "tile_key";
    private static final String PLACEHOLDER_PENDING_NAME = "pending_name";
    private static final String PLACEHOLDER_PENDING_ICON = "pending_icon";
    private static final String PLACEHOLDER_PENDING_TILE = "tile_pending";
    private static final String PLACEHOLDER_RESULT_NAME = "result_name";
    private static final String PLACEHOLDER_RESULT_ICON = "result_icon";
    private static final String PLACEHOLDER_RESULT_COUNT = "result_count";
    private static final String PLACEHOLDER_RESULT_TILE = "tile_result";

    public record KeyRow(KeyDefinition key, int held, List<Crate> opens) {}

    public record ResultRow(RewardId reward, String name, String material, int count) {}

    public record KeyView(List<KeyRow> rows) {}

    public record PendingView(List<PendingReward> rows) {}

    public record BulkView(BulkOpen.Summary summary, List<ResultRow> rows) {}

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final ManageKeys keys;
    private final CrateCatalog crates;
    private final PendingRewards pending;
    private final DeliverRewards deliver;
    private final Scheduler scheduler;
    private final Effects effects;

    private final Logger logger;

    public RewardWindows(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            ManageKeys keys,
            CrateCatalog crates,
            PendingRewards pending,
            DeliverRewards deliver,
            Scheduler scheduler,
            Effects effects,
            Logger logger) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.deliver = Objects.requireNonNull(deliver, "deliver");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_KEYS, context -> context.subject(KeyView.class).rows());
        bindings.list(
                SOURCE_PENDING, context -> context.subject(PendingView.class).rows());
        bindings.list(SOURCE_RESULTS, context -> context.subject(BulkView.class).rows());
        bindings.action(ACTION_CLAIM, this::claim);
        bindings.action(ACTION_KEYS, context -> openKeys(context.player()));
        bindings.action(ACTION_KEY_LEFT, context -> keyClicked(context, false));
        bindings.action(ACTION_KEY_RIGHT, context -> keyClicked(context, true));
        bindings.action(ACTION_PENDING, context -> openPending(context.player()));
        bindings.placeholder(PLACEHOLDER_KEY_NAME, this::keyName);
        bindings.placeholder(
                PLACEHOLDER_KEY_ICON, context -> keyRow(context).key().item().material());
        bindings.placeholder(PLACEHOLDER_KEY_TILE, this::keyTile);
        bindings.placeholder(PLACEHOLDER_PENDING_NAME, this::pendingName);
        bindings.placeholder(PLACEHOLDER_PENDING_ICON, RewardWindows::pendingIcon);
        bindings.placeholder(PLACEHOLDER_PENDING_TILE, this::pendingTile);
        bindings.placeholder(
                PLACEHOLDER_RESULT_NAME, context -> resultRow(context).name());
        bindings.placeholder(
                PLACEHOLDER_RESULT_ICON, context -> resultRow(context).material());
        bindings.placeholder(
                PLACEHOLDER_RESULT_COUNT,
                context -> String.valueOf(resultRow(context).count()));
        bindings.placeholder(PLACEHOLDER_RESULT_TILE, this::resultTile);
    }

    public void openKeys(Player player) {
        Objects.requireNonNull(player, "player");
        readOrSay(player, KEYS_MENU, Keys.KEY_HELD_NONE, () -> {
            List<KeyRow> rows = keyRows(player.getUniqueId());
            return rows.stream().anyMatch(row -> row.held() > 0) ? new KeyView(rows) : null;
        });
    }

    public void openPending(Player player) {
        Objects.requireNonNull(player, "player");
        readOrSay(player, PENDING_MENU, Keys.PENDING_NONE, () -> {
            List<PendingReward> rows = pending.of(player.getUniqueId());
            return rows.isEmpty() ? null : new PendingView(rows);
        });
    }

    public void openBulk(Player player, BulkOpen.Summary summary) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(summary, "summary");
        windows.open(player, BULK_MENU, new BulkView(summary, resultRows(summary)));
    }

    private void readOrSay(
            Player player, String menu, Keys empty, java.util.function.Supplier<@Nullable Object> subject) {
        scheduler.async(() -> {
            Object snapshot;
            try {
                snapshot = subject.get();
            } catch (RuntimeException unreadable) {
                logger.warn("Cannot read the window {} for {}", menu, player.getName(), unreadable);
                scheduler.entity(player, () -> messages.send(player, Keys.MENU_UNAVAILABLE));
                return;
            }
            if (snapshot == null) {
                scheduler.entity(player, () -> messages.send(player, empty));
                return;
            }
            Object drawn = snapshot;
            scheduler.entity(player, () -> windows.open(player, menu, drawn));
        });
    }

    private List<KeyRow> keyRows(UUID player) {
        Map<KeyId, Integer> held = keys.balancesOf(player);
        List<KeyRow> rows = new ArrayList<>();
        for (KeyDefinition key : keys.definitions()) {
            if (key.menu().hidden()) {
                continue;
            }
            List<Crate> opens = new ArrayList<>();
            for (Crate crate : crates.all()) {
                if (crate.key().key().equals(key.id())) {
                    opens.add(crate);
                }
            }
            rows.add(new KeyRow(key, held.getOrDefault(key.id(), 0), opens));
        }
        rows.sort(java.util.Comparator.comparingInt(
                        (KeyRow row) -> row.key().menu().order())
                .thenComparing(row -> row.key().id().value()));
        return List.copyOf(rows);
    }

    private List<ResultRow> resultRows(BulkOpen.Summary summary) {
        List<ResultRow> rows = new ArrayList<>();
        Optional<Crate> crate = crates.find(summary.crate());
        for (Map.Entry<RewardId, Integer> entry : summary.wonCounts().entrySet()) {
            Optional<com.uxplima.crates.domain.reward.Reward> reward =
                    crate.flatMap(one -> one.rewards().reward(entry.getKey()));
            String name = reward.map(one -> one.display().name().plain())
                    .orElse(entry.getKey().value());
            String material = reward.map(one -> one.display()
                            .icon()
                            .map(com.uxplima.crates.domain.ItemSpec::material)
                            .orElseGet(() -> one.grant().items().isEmpty()
                                    ? "PAPER"
                                    : one.grant().items().get(0).material()))
                    .orElse("PAPER");
            rows.add(new ResultRow(entry.getKey(), name, material, entry.getValue()));
        }
        return List.copyOf(rows);
    }

    private void claim(MenuActionContext context) {
        Player player = context.player();
        PendingReward row = context.entry(PendingReward.class);
        DeliverRewards.Result result = deliver.claim(player.getUniqueId(), row.id());
        switch (result) {
            case DELIVERED ->
                messages.send(
                        player,
                        Keys.PENDING_CLAIMED,
                        Text.component("reward", Texts.of(styler, row.name(), messages.localeOf(player))));
            case NO_ROOM, PARTIAL -> messages.send(player, Keys.PENDING_NO_ROOM);
            case GONE -> messages.send(player, Keys.PENDING_GONE);
        }
        openPending(player);
    }

    private String keyName(MenuContext context) {
        return Tooltips.line(Texts.of(styler, keyRow(context).key().name(), messages.localeOf(context.viewer())));
    }

    private void keyClicked(MenuActionContext context, boolean right) {
        KeyRow row = context.entry(KeyRow.class);
        List<String> lines = row.key().menu().onClick(right);
        if (lines.isEmpty()) {
            return;
        }
        try {
            effects.run(context.player(), lines);
        } catch (RuntimeException unreadable) {
            logger.warn(
                    "A click action of the key {} could not be run",
                    row.key().id().value(),
                    unreadable);
        }
    }

    private String keyTile(MenuContext context) {
        Player viewer = context.viewer();
        KeyRow row = keyRow(context);
        Locale locale = messages.localeOf(viewer);
        List<net.kyori.adventure.text.Component> opens = new ArrayList<>();
        for (Crate crate : row.opens()) {
            opens.add(Texts.of(styler, crate.name(), locale));
        }
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_KEY_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, Keys.MENU_KEY_DESCRIPTION))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                .row(messages.render(viewer, Keys.MENU_KEY_HELD_LABEL), Text.mini(String.valueOf(row.held())));
        if (!opens.isEmpty()) {
            lore = lore.row(
                    messages.render(viewer, Keys.MENU_KEY_OPENS_LABEL),
                    Tooltips.joined(opens, messages.render(viewer, Keys.MENU_SEPARATOR)));
        }
        if (row.held() == 0 && row.key().menu().hasStoreLine()) {
            lore = lore.lines(Texts.of(styler, row.key().menu().store(), locale));
        }
        return Tooltips.of(styler.theme(), Texts.of(styler, row.key().name(), locale), lore.build(), context);
    }

    private String pendingName(MenuContext context) {
        return Tooltips.line(
                Texts.of(styler, context.entry(PendingReward.class).name(), messages.localeOf(context.viewer())));
    }

    private static String pendingIcon(MenuContext context) {
        PendingReward row = context.entry(PendingReward.class);
        return row.items().isEmpty()
                ? context.localPlaceholders().getOrDefault("icon-command", "PAPER")
                : row.items().get(0).material();
    }

    private String pendingTile(MenuContext context) {
        Player viewer = context.viewer();
        PendingReward row = context.entry(PendingReward.class);
        net.kyori.adventure.text.Component from = row.crate()
                .map(crate -> crateName(crate, messages.localeOf(viewer)))
                .orElseGet(() -> messages.render(viewer, Keys.MENU_PENDING_FROM_NO_CRATE));
        return Tooltips.of(
                styler.theme(),
                Texts.of(styler, row.name(), messages.localeOf(viewer)),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_PENDING_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_PENDING_DESCRIPTION))
                        .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                        .row(messages.render(viewer, Keys.MENU_PENDING_FROM_LABEL), from)
                        .row(
                                messages.render(viewer, Keys.MENU_PENDING_WHEN_LABEL),
                                TimeText.since(messages, viewer, row.decidedAt()))
                        .action(messages.render(viewer, Keys.MENU_PENDING_ACTION_CLAIM))
                        .build(),
                context);
    }

    private net.kyori.adventure.text.Component crateName(
            com.uxplima.crates.domain.CrateId crate, java.util.Locale locale) {
        return crates.find(crate)
                .map(found -> Texts.of(styler, found.name(), locale))
                .orElseGet(() -> Text.mini(crate.value()));
    }

    private String resultTile(MenuContext context) {
        Player viewer = context.viewer();
        ResultRow row = resultRow(context);
        BulkOpen.Summary summary = context.subject(BulkView.class).summary();
        return Tooltips.of(
                styler.theme(),
                Texts.line(styler, row.name(), messages.localeOf(viewer)),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_BULK_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_BULK_DESCRIPTION))
                        .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                        .row(
                                messages.render(viewer, Keys.MENU_BULK_OPENED_LABEL),
                                Text.mini(String.valueOf(summary.opened())))
                        .row(
                                messages.render(viewer, Keys.MENU_BULK_COUNT_LABEL),
                                Text.mini(String.valueOf(row.count())))
                        .lines(cappedNote(viewer, summary))
                        .build(),
                context);
    }

    private List<net.kyori.adventure.text.Component> cappedNote(Player viewer, BulkOpen.Summary summary) {
        return summary.capped()
                ? List.of(messages.render(
                        viewer, Keys.MENU_BULK_CAPPED, Text.placeholder("cap", String.valueOf(summary.opened()))))
                : List.of();
    }

    private static KeyRow keyRow(MenuContext context) {
        return context.entry(KeyRow.class);
    }

    private static ResultRow resultRow(MenuContext context) {
        return context.entry(ResultRow.class);
    }
}
