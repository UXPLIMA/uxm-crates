package com.uxplima.crates.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.application.message.Keys;
import com.uxplima.uxmlib.board.BoardText;
import org.jspecify.annotations.Nullable;

public final class CratesBoardText implements BoardText {

    @FunctionalInterface
    public interface Words {
        String of(Keys key, @Nullable UUID reader, Map<String, String> values);
    }

    private final Words words;

    public CratesBoardText(Words words) {
        this.words = Objects.requireNonNull(words, "words");
    }

    @Override
    public String nobody(@Nullable UUID reader) {
        return words.of(Keys.PLACEHOLDER_NOBODY, reader, Map.of());
    }

    @Override
    public String none(@Nullable UUID reader) {
        return words.of(Keys.PLACEHOLDER_NONE, reader, Map.of());
    }

    @Override
    public String resets(@Nullable UUID reader, Left left) {
        return switch (left) {
            case Left.Days days ->
                words.of(
                        Keys.PLACEHOLDER_RESETS_DAYS,
                        reader,
                        Map.of("days", String.valueOf(days.days()), "hours", String.valueOf(days.hours())));
            case Left.Hours hours ->
                words.of(
                        Keys.PLACEHOLDER_RESETS_HOURS,
                        reader,
                        Map.of("hours", String.valueOf(hours.hours()), "minutes", String.valueOf(hours.minutes())));
            case Left.Minutes minutes ->
                words.of(Keys.PLACEHOLDER_RESETS_MINUTES, reader, Map.of("minutes", String.valueOf(minutes.minutes())));
        };
    }
}
