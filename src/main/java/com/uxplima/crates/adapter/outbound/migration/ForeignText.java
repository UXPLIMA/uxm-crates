package com.uxplima.crates.adapter.outbound.migration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ForeignText {

    private static final Pattern LEGACY = Pattern.compile("[&§][0-9a-fk-orA-FK-OR]");

    private static final Pattern LABELLED = Pattern.compile("(?i)\\bitem\\s*:\\s*([a-z0-9_]+)");

    private static final Pattern LABELLED_AMOUNT = Pattern.compile("(?i)\\bamount\\s*:\\s*(\\d+)");

    private static final Pattern PLAIN = Pattern.compile("(?i)^([a-z0-9_]+)(?:\\s*[:x ]\\s*(\\d+))?$");

    private ForeignText() {}

    public static String plain(String written) {
        Objects.requireNonNull(written, "written");
        return LEGACY.matcher(written).replaceAll("").strip();
    }

    public static List<String> plainLines(List<String> written) {
        Objects.requireNonNull(written, "written");
        List<String> lines = new ArrayList<>(written.size());
        for (String line : written) {
            String cleaned = plain(line);
            if (!cleaned.isEmpty()) {
                lines.add(cleaned);
            }
        }
        return List.copyOf(lines);
    }

    public static Optional<String> item(String written) {
        Objects.requireNonNull(written, "written");
        String line = written.strip();
        if (line.isEmpty()) {
            return Optional.empty();
        }
        Matcher labelled = LABELLED.matcher(line);
        if (labelled.find()) {
            Matcher amount = LABELLED_AMOUNT.matcher(line);
            return Optional.of(shorthand(labelled.group(1), amount.find() ? amount.group(1) : "1"));
        }
        Matcher plain = PLAIN.matcher(line);
        return plain.matches() ? Optional.of(shorthand(plain.group(1), plain.group(2))) : Optional.empty();
    }

    public static Optional<String> material(String written) {
        Objects.requireNonNull(written, "written");
        return item(written).map(shorthand -> shorthand.substring(0, shorthand.indexOf(' ')));
    }

    public static List<String> items(List<String> written) {
        Objects.requireNonNull(written, "written");
        List<String> found = new ArrayList<>();
        for (String line : written) {
            item(line).ifPresent(found::add);
        }
        return List.copyOf(found);
    }

    public static List<String> items(String where, List<String> written, List<String> notes) {
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(written, "written");
        Objects.requireNonNull(notes, "notes");
        List<String> found = new ArrayList<>();
        for (String line : written) {
            Optional<String> read = item(line);
            if (read.isPresent()) {
                found.add(read.get());
            } else if (!line.isBlank()) {
                notes.add(where + ": this item line could not be read, so the reward gives it no longer: "
                        + line.strip());
            }
        }
        return List.copyOf(found);
    }

    public static String colourNote() {
        return "every colour code was taken off every name and lore line that was read. This plugin's content"
                + " names a role from theme.conf and never a colour, so a colour carried across would survive a"
                + " repaint of the server and the crates would be the one thing that did not change with it.";
    }

    private static String shorthand(String material, @org.jspecify.annotations.Nullable String amount) {
        int count = 1;
        if (amount != null) {
            try {
                count = Math.max(1, Math.min(64, Integer.parseInt(amount)));
            } catch (NumberFormatException notANumber) {
                count = 1;
            }
        }
        return material.toUpperCase(Locale.ROOT) + " " + count;
    }
}
