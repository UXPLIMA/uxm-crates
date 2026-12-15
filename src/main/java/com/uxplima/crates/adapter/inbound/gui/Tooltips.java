package com.uxplima.crates.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmlib.gui.style.Tiles;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.style.Theme;

final class Tooltips {

    private static final String HEADER = "header";

    private static final String BREAK = MiniMessage.miniMessage().serialize(Component.newline());

    private Tooltips() {}

    static String of(Theme theme, Component title, Component lore, MenuContext context) {
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(context, "context");
        int slot = context.slot();
        return of(slot < 0 ? Tiles.titled(theme, title, lore, HEADER) : Tiles.titled(theme, title, lore, slot));
    }

    static String of(Theme theme, Component title, Component lore, String meaning) {
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(meaning, "meaning");
        return of(Tiles.titled(theme, title, lore, meaning));
    }

    static String of(Component lore) {
        Objects.requireNonNull(lore, "lore");
        String written = line(lore);
        while (written.endsWith(BREAK + Tiles.PADDING + BREAK + Tiles.PADDING)) {
            written = written.substring(0, written.length() - (BREAK + Tiles.PADDING).length());
        }
        return written;
    }

    static String line(Component words) {
        Objects.requireNonNull(words, "words");
        return MiniMessage.miniMessage().serialize(words);
    }

    static Component joined(List<Component> names, Component separator) {
        Objects.requireNonNull(names, "names");
        Objects.requireNonNull(separator, "separator");
        Component joined = Component.empty();
        for (int index = 0; index < names.size(); index++) {
            if (index > 0) {
                joined = joined.append(separator);
            }
            joined = joined.append(names.get(index));
        }
        return joined;
    }
}
