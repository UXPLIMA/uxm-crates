package com.uxplima.crates.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.CountRerolls;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.application.RerollOpening;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.Permissions;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.reroll.RerollGroup;
import com.uxplima.crates.domain.reroll.RerollLadder;
import com.uxplima.crates.domain.reward.PendingReward;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class RerollWindow {

    public static final String MENU = "reroll";

    public static final int ROWS = 3;

    private static final String ACTION_LOOK = "crates:reroll-look";
    private static final String ACTION_ACCEPT = "crates:reroll-accept";
    private static final String ACTION_AGAIN = "crates:reroll-again";
    private static final String PLACEHOLDER_REWARD = "reroll_reward";
    private static final String PLACEHOLDER_ICON = "reroll_icon";
    private static final String PLACEHOLDER_LEFT = "reroll_left";
    private static final String PLACEHOLDER_LOOK_TILE = "tile_reroll_look";
    private static final String PLACEHOLDER_ACCEPT_TILE = "tile_reroll_accept";
    private static final String PLACEHOLDER_AGAIN_TILE = "tile_reroll_again";
    private static final String ICON_FALLBACK = "icon-reward";
    private static final String DEFAULT_ICON = "PAPER";

    public record View(
            OpenCrate.Outcome.Opened opened,
            int left,
            int used,
            Optional<Localised> nextRung,
            Consumer<OpenCrate.Outcome.Opened> onKept) {

        public View {
            Objects.requireNonNull(opened, "opened");
            Objects.requireNonNull(nextRung, "nextRung");
            Objects.requireNonNull(onKept, "onKept");
        }
    }

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final CountRerolls rerolls;
    private final RerollOpening reroll;
    private final Permissions permissions;
    private final PluginSettings settings;
    private final Scheduler scheduler;
    private final Logger logger;

    public RerollWindow(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            CountRerolls rerolls,
            RerollOpening reroll,
            Permissions permissions,
            PluginSettings settings,
            Scheduler scheduler,
            Logger logger) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.rerolls = Objects.requireNonNull(rerolls, "rerolls");
        this.reroll = Objects.requireNonNull(reroll, "reroll");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(bindings, "bindings");

        bindings.action(ACTION_LOOK, this::look);
        bindings.action(ACTION_ACCEPT, this::accept);
        bindings.action(ACTION_AGAIN, this::again);
        bindings.placeholder(PLACEHOLDER_REWARD, this::rewardName);
        bindings.placeholder(PLACEHOLDER_ICON, RerollWindow::icon);
        bindings.placeholder(
                PLACEHOLDER_LEFT, context -> String.valueOf(view(context).left()));
        bindings.placeholder(PLACEHOLDER_LOOK_TILE, this::lookTile);
        bindings.placeholder(PLACEHOLDER_ACCEPT_TILE, this::acceptTile);
        bindings.placeholder(PLACEHOLDER_AGAIN_TILE, this::againTile);
    }

    public void offer(Player player, OpenCrate.Outcome.Opened opened, Consumer<OpenCrate.Outcome.Opened> onKept) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(opened, "opened");
        Objects.requireNonNull(onKept, "onKept");
        if (opened.decided().isEmpty()) {
            onKept.accept(opened);
            return;
        }
        scheduler.async(() -> {
            RerollLadder ladder = settings.current().rerolls();
            int left;
            try {
                left = rerolls.available(player.getUniqueId(), ladder);
            } catch (RuntimeException unreadable) {
                logger.warn("Cannot read the rerolls of {}", player.getName(), unreadable);
                scheduler.entity(player, () -> onKept.accept(opened));
                return;
            }
            Optional<Localised> next = ladder.nextAbove(node -> permissions.has(player.getUniqueId(), node))
                    .map(RerollGroup::refusal);
            scheduler.entity(player, () -> show(player, new View(opened, left, 0, next, onKept)));
        });
    }

    private void show(Player player, View view) {
        if (view.left() < 1) {
            view.onKept().accept(view.opened());
            return;
        }
        messages.send(player, Keys.REROLL_WAITING);
        windows.open(player, MENU, view);
    }

    private void look(MenuActionContext context) {
        Player player = context.player();
        messages.send(
                player,
                Keys.OPEN_WON,
                Text.component("reward", wonName(view(context.context()), messages.localeOf(player))));
    }

    private void accept(MenuActionContext context) {
        Player player = context.player();
        View view = view(context.context());
        player.closeInventory();
        messages.send(player, Keys.REROLL_ACCEPTED, Text.component("reward", wonName(view, messages.localeOf(player))));
        view.onKept().accept(view.opened());
    }

    private void again(MenuActionContext context) {
        Player player = context.player();
        View view = view(context.context());
        if (view.left() < 1) {
            messages.send(player, Keys.REROLL_NONE);
            return;
        }
        OpenCrate.Outcome.Opened opened = view.opened();
        scheduler.async(() -> {
            RerollOpening.Outcome outcome;
            try {
                outcome = reroll.roll(
                        player.getUniqueId(),
                        opened.crate(),
                        opened.decided(),
                        opened.openingNumber(),
                        view.used(),
                        settings.current().rerolls(),
                        settings.current().rerollPrice());
            } catch (RuntimeException failed) {
                logger.warn("The reroll of {} failed for {}", opened.crate().id(), player.getName(), failed);
                scheduler.entity(player, () -> messages.send(player, Keys.MENU_UNAVAILABLE));
                return;
            }
            scheduler.entity(player, () -> present(player, view, outcome));
        });
    }

    private void present(Player player, View view, RerollOpening.Outcome outcome) {
        OpenCrate.Outcome.Opened opened = new OpenCrate.Outcome.Opened(
                view.opened().crate(),
                outcome instanceof RerollOpening.Outcome.Rolled rolled
                        ? rolled.result()
                        : view.opened().result(),
                outcome.decided(),
                view.opened().openingNumber());
        if (outcome instanceof RerollOpening.Outcome.Refused refused) {
            messages.send(player, refusalOf(refused.reason()));
            windows.open(player, MENU, new View(opened, view.left(), view.used(), view.nextRung(), view.onKept()));
            return;
        }
        messages.send(
                player,
                Keys.REROLL_USED,
                Text.component("reward", wonName(opened.decided(), messages.localeOf(player))));
        windows.open(player, MENU, new View(opened, view.left() - 1, view.used() + 1, view.nextRung(), view.onKept()));
    }

    private static Keys refusalOf(RerollOpening.Refusal reason) {
        return switch (reason) {
            case NONE_LEFT -> Keys.REROLL_NONE;
            case ALREADY_TAKEN -> Keys.REROLL_TAKEN;
            case NOTHING_TO_GIVE -> Keys.REROLL_NOTHING;
        };
    }

    private String rewardName(MenuContext context) {
        return Tooltips.line(wonName(view(context), messages.localeOf(context.viewer())));
    }

    private static String icon(MenuContext context) {
        List<PendingReward> rows = view(context).opened().decided();
        for (PendingReward row : rows) {
            if (!row.items().isEmpty()) {
                return row.items().get(0).material();
            }
        }
        return context.localPlaceholders().getOrDefault(ICON_FALLBACK, DEFAULT_ICON);
    }

    private String lookTile(MenuContext context) {
        return wonTile(context, Keys.MENU_REROLL_LOOK, Keys.MENU_REROLL_ACTION_LOOK);
    }

    private String acceptTile(MenuContext context) {
        return wonTile(context, Keys.MENU_REROLL_ACCEPT, Keys.MENU_REROLL_ACTION_ACCEPT);
    }

    private String wonTile(MenuContext context, Keys title, Keys action) {
        Player viewer = context.viewer();
        List<Component> won = wonLines(view(context), messages.localeOf(viewer));
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_REROLL_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, Keys.MENU_REROLL_WON_DESCRIPTION))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS));
        if (!won.isEmpty()) {
            lore = lore.row(
                    messages.render(viewer, Keys.MENU_REROLL_WON_LABEL),
                    Tooltips.joined(won, messages.render(viewer, Keys.MENU_SEPARATOR)));
        }
        return Tooltips.of(
                styler.theme(),
                messages.render(viewer, title),
                lore.action(messages.render(viewer, action)).build(),
                context);
    }

    private String againTile(MenuContext context) {
        Player viewer = context.viewer();
        View view = view(context);
        Locale locale = messages.localeOf(viewer);
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_REROLL_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, Keys.MENU_REROLL_AGAIN_DESCRIPTION))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                .row(messages.render(viewer, Keys.MENU_REROLL_LEFT_LABEL), Text.mini(String.valueOf(view.left())));
        if (view.left() < 1 && view.nextRung().isPresent()) {
            lore = lore.lines(Texts.of(styler, view.nextRung().get(), locale));
        }
        return Tooltips.of(
                styler.theme(),
                messages.render(viewer, Keys.MENU_REROLL_AGAIN),
                lore.action(messages.render(viewer, Keys.MENU_REROLL_ACTION_AGAIN))
                        .build(),
                context);
    }

    private Component wonName(View view, Locale locale) {
        return wonName(view.opened().decided(), locale);
    }

    private Component wonName(List<PendingReward> rows, Locale locale) {
        return rows.isEmpty() ? Component.empty() : Texts.of(styler, rows.get(0).name(), locale);
    }

    private List<Component> wonLines(View view, Locale locale) {
        List<Component> lines = new ArrayList<>();
        for (PendingReward row : view.opened().decided()) {
            lines.add(Texts.of(styler, row.name(), locale));
        }
        return List.copyOf(lines);
    }

    private static View view(MenuContext context) {
        return context.subject(View.class);
    }
}
