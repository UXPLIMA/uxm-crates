package com.uxplima.crates.adapter.inbound;

import java.time.Duration;
import java.util.Objects;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.crates.application.message.Keys;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class TimeText {

    private static final long SECONDS_IN_A_DAY = 86_400;

    private static final long SECONDS_IN_AN_HOUR = 3_600;

    private static final long SECONDS_IN_A_MINUTE = 60;

    private TimeText() {}

    public static Component of(Messages messages, Audience viewer, Duration left) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(left, "left");
        long seconds = Math.max(0, left.toSeconds());
        long days = seconds / SECONDS_IN_A_DAY;
        long hours = seconds % SECONDS_IN_A_DAY / SECONDS_IN_AN_HOUR;
        long minutes = seconds % SECONDS_IN_AN_HOUR / SECONDS_IN_A_MINUTE;
        long remainder = seconds % SECONDS_IN_A_MINUTE;
        if (days > 0) {
            return messages.render(viewer, Keys.TIME_DAYS, number("days", days), number("hours", hours));
        }
        if (hours > 0) {
            return messages.render(viewer, Keys.TIME_HOURS, number("hours", hours), number("minutes", minutes));
        }
        if (minutes > 0) {
            return messages.render(viewer, Keys.TIME_MINUTES, number("minutes", minutes), number("seconds", remainder));
        }
        return messages.render(viewer, Keys.TIME_SECONDS, number("seconds", remainder));
    }

    public static Component since(Messages messages, Audience viewer, java.time.Instant then) {
        Objects.requireNonNull(then, "then");
        return of(messages, viewer, Duration.between(then, java.time.Instant.now()));
    }

    private static net.kyori.adventure.text.minimessage.tag.resolver.TagResolver number(String name, long value) {
        return Text.placeholder(name, String.valueOf(value));
    }
}
