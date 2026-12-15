package com.uxplima.crates.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.domain.Localised;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.style.Styler;

public final class Texts {

    private Texts() {}

    public static Component of(Styler styler, Localised content, Locale locale) {
        Objects.requireNonNull(styler, "styler");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(locale, "locale");
        return Text.mini(styler.apply(content.in(locale), locale));
    }

    public static List<Component> of(Styler styler, List<Localised> lines, Locale locale) {
        Objects.requireNonNull(styler, "styler");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(locale, "locale");
        List<Component> drawn = new ArrayList<>(lines.size());
        for (Localised line : inOneLanguage(lines, locale)) {
            drawn.add(of(styler, line, locale));
        }
        return List.copyOf(drawn);
    }

    public static List<Localised> inOneLanguage(List<Localised> lines, Locale locale) {
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(locale, "locale");
        if (lines.stream().noneMatch(line -> line.writes(locale))) {
            return List.copyOf(lines);
        }
        return lines.stream()
                .filter(line -> line.writes(locale) || line.byLocale().isEmpty())
                .toList();
    }

    public static Component line(Styler styler, String written, Locale locale) {
        Objects.requireNonNull(styler, "styler");
        Objects.requireNonNull(written, "written");
        Objects.requireNonNull(locale, "locale");
        return Text.mini(styler.apply(written, locale));
    }

    public static String styled(Styler styler, String written, Locale locale) {
        Objects.requireNonNull(styler, "styler");
        Objects.requireNonNull(written, "written");
        Objects.requireNonNull(locale, "locale");
        return styler.apply(written, locale);
    }
}
