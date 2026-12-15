package com.uxplima.crates.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.IntSupplier;

import org.bukkit.entity.Player;

import com.uxplima.crates.application.message.Keys;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class EditorHome {

    public static final String MENU = "editor-root";

    public static final int ROWS = 3;

    private static final String ACTION_HOME = "crates:editor-home";

    private static final String PLACEHOLDER_CRATES = "tile_editor_crates";
    private static final String PLACEHOLDER_KEYS = "tile_editor_keys";

    public record View(int crates, int keys) {}

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final IntSupplier crateCount;
    private final IntSupplier keyCount;
    private final Scheduler scheduler;

    public EditorHome(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            IntSupplier crateCount,
            IntSupplier keyCount,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.crateCount = Objects.requireNonNull(crateCount, "crateCount");
        this.keyCount = Objects.requireNonNull(keyCount, "keyCount");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(bindings, "bindings");

        bindings.action(ACTION_HOME, context -> open(context.player()));
        bindings.placeholder(PLACEHOLDER_CRATES, this::crateTile);
        bindings.placeholder(PLACEHOLDER_KEYS, this::keyTile);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.async(() -> {
            View view = new View(crateCount.getAsInt(), keyCount.getAsInt());
            scheduler.entity(player, () -> windows.open(player, MENU, view));
        });
    }

    private String crateTile(MenuContext context) {
        return tile(
                context,
                Keys.MENU_EDITOR_HOME_CRATES,
                Keys.MENU_EDITOR_HOME_CRATES_DESCRIPTION,
                Keys.MENU_EDITOR_HOME_CRATES_LABEL,
                context.subject(View.class).crates());
    }

    private String keyTile(MenuContext context) {
        return tile(
                context,
                Keys.MENU_EDITOR_HOME_KEYS,
                Keys.MENU_EDITOR_HOME_KEYS_DESCRIPTION,
                Keys.MENU_EDITOR_HOME_KEYS_LABEL,
                context.subject(View.class).keys());
    }

    private String tile(MenuContext context, Keys title, Keys description, Keys label, int count) {
        Player viewer = context.viewer();
        return Tooltips.of(
                styler.theme(),
                messages.render(viewer, title),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_EDITOR_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, description))
                        .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                        .row(messages.render(viewer, label), Text.mini(String.valueOf(count)))
                        .action(messages.render(viewer, Keys.MENU_EDITOR_HOME_ACTION))
                        .build(),
                context);
    }
}
