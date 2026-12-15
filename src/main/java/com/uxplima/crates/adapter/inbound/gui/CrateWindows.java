package com.uxplima.crates.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.inbound.CrateFlow;
import com.uxplima.crates.adapter.inbound.TimeText;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.Cooldowns;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.KeyPayment;
import com.uxplima.crates.application.port.Permissions;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.OpenCooldown;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class CrateWindows {

    public static final String MENU = "crates";

    public static final int ROWS = 6;

    private static final String SOURCE_CRATES = "crates:crates";
    private static final String ACTION_OPEN = "crates:open";

    private static final String ACTION_BACK = "crates:open-list";

    private static final String ACTION_PREVIEW = "crates:preview";
    private static final String PLACEHOLDER_NAME = "crate_name";
    private static final String PLACEHOLDER_ICON = "crate_icon";
    private static final String PLACEHOLDER_KEYS = "crate_keys";
    private static final String PLACEHOLDER_TILE = "tile_crate";
    private static final String PLACEHOLDER_KEYS_TILE = "tile_keys_button";
    private static final String PLACEHOLDER_PENDING_TILE = "tile_pending_button";

    public record Row(Crate crate, int keysHeld, Optional<java.time.Duration> waiting, boolean allowed) {}

    public record View(List<Row> rows) {

        public View {
            rows = List.copyOf(rows);
        }
    }

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final CrateCatalog crates;
    private final KeyPayment keys;
    private final Cooldowns cooldowns;
    private final Permissions permissions;
    private final CrateFlow flow;
    private final PreviewWindow preview;
    private final Scheduler scheduler;
    private final Logger logger;

    public CrateWindows(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            CrateCatalog crates,
            KeyPayment keys,
            Cooldowns cooldowns,
            Permissions permissions,
            CrateFlow flow,
            PreviewWindow preview,
            Scheduler scheduler,
            Logger logger) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.flow = Objects.requireNonNull(flow, "flow");
        this.preview = Objects.requireNonNull(preview, "preview");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_CRATES, context -> context.subject(View.class).rows());
        bindings.action(ACTION_OPEN, this::open);
        bindings.action(ACTION_BACK, context -> open(context.player()));
        bindings.action(ACTION_PREVIEW, this::preview);
        bindings.placeholder(PLACEHOLDER_NAME, this::name);
        bindings.placeholder(PLACEHOLDER_ICON, CrateWindows::icon);
        bindings.placeholder(
                PLACEHOLDER_KEYS, context -> String.valueOf(row(context).keysHeld()));
        bindings.placeholder(PLACEHOLDER_TILE, this::tile);
        bindings.placeholder(PLACEHOLDER_KEYS_TILE, this::keysButton);
        bindings.placeholder(PLACEHOLDER_PENDING_TILE, this::pendingButton);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.async(() -> {
            View snapshot;
            try {
                snapshot = read(player.getUniqueId());
            } catch (RuntimeException unreadable) {
                logger.warn("Cannot read the crate list of {}", player.getName(), unreadable);
                scheduler.entity(player, () -> messages.send(player, Keys.MENU_UNAVAILABLE));
                return;
            }
            scheduler.entity(player, () -> windows.open(player, MENU, snapshot));
        });
    }

    private View read(UUID player) {
        List<Row> rows = new ArrayList<>();
        for (Crate crate : crates.all()) {
            boolean allowed = crate.permission().isEmpty()
                    || permissions.has(player, crate.permission().get());
            rows.add(new Row(crate, keys.available(player, crate.key()), waiting(player, crate), allowed));
        }
        return new View(rows);
    }

    private Optional<java.time.Duration> waiting(UUID player, Crate crate) {
        OpenCooldown cooldown = crate.cooldown();
        if (cooldown.isDisabled()) {
            return Optional.empty();
        }
        Optional<java.time.Instant> last = cooldowns.lastOpening(player, crate.id());
        if (last.isEmpty()) {
            return Optional.empty();
        }
        if (cooldown.isOnceOnly()) {
            return Optional.of(java.time.Duration.ofSeconds(Long.MAX_VALUE));
        }
        java.time.Instant next = last.get().plusSeconds(cooldown.seconds());
        java.time.Duration left = java.time.Duration.between(java.time.Instant.now(), next);
        return left.isNegative() ? Optional.empty() : Optional.of(left);
    }

    private void open(MenuActionContext context) {
        Row row = row(context.context());
        Player player = context.player();
        player.closeInventory();
        flow.open(
                player,
                OpenCrate.Request.byCommand(player.getUniqueId(), row.crate().id()),
                Optional.empty());
    }

    private void preview(MenuActionContext context) {
        preview.open(context.player(), row(context.context()).crate().id());
    }

    private String name(MenuContext context) {
        return Tooltips.line(Texts.of(styler, row(context).crate().name(), messages.localeOf(context.viewer())));
    }

    private static String icon(MenuContext context) {
        Crate crate = row(context).crate();
        return crate.shape() instanceof com.uxplima.crates.domain.crate.CrateShape.Block block
                ? block.material()
                : context.localPlaceholders().getOrDefault("icon-menu", "CHEST");
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        Row row = row(context);
        Component waiting = row.waiting()
                .map(left -> TimeText.of(messages, viewer, left))
                .orElseGet(() -> messages.render(viewer, Keys.MENU_CRATE_READY));
        boolean keyed = row.crate().key().needed();
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_CRATE_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, keyed ? Keys.MENU_CRATE_DESCRIPTION : Keys.MENU_CRATE_DESCRIPTION_PAID))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS));
        if (keyed) {
            lore = lore.row(
                    messages.render(viewer, Keys.MENU_CRATE_KEYS_LABEL), Text.mini(String.valueOf(row.keysHeld())));
        }
        lore = lore.status(messages.render(viewer, Keys.MENU_CRATE_COOLDOWN_LABEL), waiting);
        return Tooltips.of(
                styler.theme(),
                Texts.of(styler, row.crate().name(), messages.localeOf(viewer)),
                lore.action(clicks(viewer, row)).build(),
                context);
    }

    private String keysButton(MenuContext context) {
        Player viewer = context.viewer();
        return Tooltips.of(
                styler.theme(),
                messages.render(viewer, Keys.MENU_CRATES_KEYS_TITLE),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_CRATES_KEYS_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_CRATES_KEYS_DESCRIPTION))
                        .action(messages.render(viewer, Keys.MENU_CRATES_KEYS_ACTION))
                        .build(),
                context);
    }

    private String pendingButton(MenuContext context) {
        Player viewer = context.viewer();
        return Tooltips.of(
                styler.theme(),
                messages.render(viewer, Keys.MENU_CRATES_PENDING_TITLE),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_CRATES_PENDING_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_CRATES_PENDING_DESCRIPTION))
                        .action(messages.render(viewer, Keys.MENU_CRATES_PENDING_ACTION))
                        .build(),
                context);
    }

    private Component clicks(Player viewer, Row row) {
        if (!row.allowed()) {
            return messages.render(viewer, Keys.MENU_CRATE_ACTION_LOCKED);
        }
        return messages.render(viewer, Keys.MENU_CRATE_ACTION_OPEN)
                .appendNewline()
                .append(messages.render(viewer, Keys.MENU_CRATE_ACTION_PREVIEW));
    }

    private static Row row(MenuContext context) {
        return context.entry(Row.class);
    }
}
