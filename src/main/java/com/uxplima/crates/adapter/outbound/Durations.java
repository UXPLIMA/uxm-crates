package com.uxplima.crates.adapter.outbound;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Durations {

    private static final Pattern PART = Pattern.compile("(\\d+)([smhdw])");

    private Durations() {}

    static Optional<Duration> parse(String written) {
        Objects.requireNonNull(written, "written");
        String trimmed = written.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty() || "0".equals(trimmed)) {
            return Optional.empty();
        }
        if (trimmed.chars().allMatch(Character::isDigit)) {
            return Optional.of(Duration.ofSeconds(Long.parseLong(trimmed)));
        }
        Matcher matcher = PART.matcher(trimmed);
        Duration total = Duration.ZERO;
        int covered = 0;
        while (matcher.find()) {
            total = total.plus(
                    unit(Long.parseLong(matcher.group(1)), matcher.group(2).charAt(0)));
            covered += matcher.group().length();
        }
        if (covered != trimmed.length() || total.isZero()) {
            return Optional.empty();
        }
        return Optional.of(total);
    }

    private static Duration unit(long amount, char letter) {
        return switch (letter) {
            case 's' -> Duration.ofSeconds(amount);
            case 'm' -> Duration.ofMinutes(amount);
            case 'h' -> Duration.ofHours(amount);
            case 'd' -> Duration.ofDays(amount);
            case 'w' -> Duration.ofDays(amount * 7);
            default -> throw new IllegalStateException("the pattern cannot match " + letter);
        };
    }
}
