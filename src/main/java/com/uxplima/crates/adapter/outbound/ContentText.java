package com.uxplima.crates.adapter.outbound;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import com.uxplima.crates.domain.Localised;
import org.spongepowered.configurate.ConfigurationNode;

final class ContentText {

    private static final String ENGLISH = "en";

    private ContentText() {}

    static Localised read(ConfigurationNode node, String fallback) {
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(fallback, "fallback");
        if (node.virtual() || (node.empty() && node.rawScalar() == null)) {
            return Localised.of(fallback);
        }
        if (!node.isMap()) {
            String written = node.getString(fallback);
            String value = written == null ? fallback : written;
            return ContentLines.named(value).orElseGet(() -> Localised.of(value));
        }
        Map<Locale, String> byLocale = new TreeMap<>(Comparator.comparing(Locale::toLanguageTag));
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            String tag = String.valueOf(entry.getKey());
            String value = entry.getValue().getString("");
            if (value == null || value.isEmpty()) {
                continue;
            }
            Locale locale = Locale.forLanguageTag(tag.replace('_', '-'));
            if (!locale.getLanguage().isEmpty()) {
                byLocale.put(locale, value);
            }
        }
        return new Localised(byLocale, plainOf(byLocale, fallback));
    }

    private static String plainOf(Map<Locale, String> byLocale, String fallback) {
        for (Map.Entry<Locale, String> entry : byLocale.entrySet()) {
            if (ENGLISH.equals(entry.getKey().getLanguage())) {
                return entry.getValue();
            }
        }
        for (String value : byLocale.values()) {
            return value;
        }
        return fallback;
    }

    static List<Localised> readLines(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        List<Localised> lines = new ArrayList<>();
        if (node.isList()) {
            for (ConfigurationNode child : node.childrenList()) {
                lines.add(read(child, ""));
            }
            return List.copyOf(lines);
        }
        if (node.isMap()) {
            Map<Locale, List<String>> byLocale = new TreeMap<>(Comparator.comparing(Locale::toLanguageTag));
            int longest = 0;
            for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                    node.childrenMap().entrySet()) {
                Locale locale =
                        Locale.forLanguageTag(String.valueOf(entry.getKey()).replace('_', '-'));
                List<String> written = new ArrayList<>();
                for (ConfigurationNode child : entry.getValue().childrenList()) {
                    written.add(child.getString(""));
                }
                byLocale.put(locale, written);
                longest = Math.max(longest, written.size());
            }
            for (int index = 0; index < longest; index++) {
                lines.add(lineAt(byLocale, index));
            }
        }
        return List.copyOf(lines);
    }

    private static Localised lineAt(Map<Locale, List<String>> byLocale, int index) {
        Map<Locale, String> line = new TreeMap<>(Comparator.comparing(Locale::toLanguageTag));
        for (Map.Entry<Locale, List<String>> entry : byLocale.entrySet()) {
            List<String> written = entry.getValue();
            if (index < written.size()) {
                line.put(entry.getKey(), written.get(index));
            }
        }
        return new Localised(line, plainOf(line, ""));
    }
}
