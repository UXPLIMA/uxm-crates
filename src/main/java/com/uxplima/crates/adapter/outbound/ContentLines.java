package com.uxplima.crates.adapter.outbound;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.Localised;

public final class ContentLines {

    private static volatile Map<Locale, Map<String, String>> lines = Map.of();
    private static volatile Locale fallback = Locale.ENGLISH;

    private ContentLines() {}

    public static void use(Map<Locale, Map<String, String>> entries, Locale defaultLocale) {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(defaultLocale, "defaultLocale");
        Map<Locale, Map<String, String>> copy = new LinkedHashMap<>();
        entries.forEach((locale, written) -> copy.put(locale, Map.copyOf(written)));
        lines = Map.copyOf(copy);
        fallback = defaultLocale;
    }

    static Optional<Localised> named(String written) {
        if (!written.startsWith("@") || written.length() < 2) {
            return Optional.empty();
        }
        String path = written.substring(1);
        Map<Locale, String> byLocale = new LinkedHashMap<>();
        lines.forEach((locale, entries) -> {
            String line = entries.get(path);
            if (line != null) {
                byLocale.put(locale, line);
            }
        });
        if (byLocale.isEmpty()) {
            return Optional.empty();
        }
        String plain = byLocale.getOrDefault(
                fallback,
                byLocale.getOrDefault(
                        Locale.ENGLISH, byLocale.values().iterator().next()));
        return Optional.of(new Localised(byLocale, plain));
    }
}
