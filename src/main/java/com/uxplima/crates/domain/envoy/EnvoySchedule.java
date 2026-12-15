package com.uxplima.crates.domain.envoy;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record EnvoySchedule(List<LocalTime> times, Duration every) {

    private static final EnvoySchedule MANUAL = new EnvoySchedule(List.of(), Duration.ZERO);

    public EnvoySchedule {
        Objects.requireNonNull(times, "times");
        Objects.requireNonNull(every, "every");
        times = times.stream().sorted().toList();
        if (every.isNegative()) {
            throw new IllegalArgumentException("an envoy interval is not negative, and this one is " + every);
        }
    }

    public static EnvoySchedule manual() {
        return MANUAL;
    }

    public boolean isManual() {
        return times.isEmpty() && every.isZero();
    }

    public Optional<Instant> nextAfter(Instant now, Optional<Instant> lastRun, ZoneId zone) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(lastRun, "lastRun");
        Objects.requireNonNull(zone, "zone");
        if (!times.isEmpty()) {
            return Optional.of(nextTimeOfDay(now, zone));
        }
        if (every.isZero()) {
            return Optional.empty();
        }
        return Optional.of(lastRun.map(last -> last.plus(every)).orElse(now));
    }

    public Optional<Duration> waitFrom(Instant now, Optional<Instant> lastRun, ZoneId zone) {
        return nextAfter(now, lastRun, zone).map(next -> {
            Duration left = Duration.between(now, next);
            return left.isNegative() ? Duration.ZERO : left;
        });
    }

    private Instant nextTimeOfDay(Instant now, ZoneId zone) {
        ZonedDateTime here = now.atZone(zone);
        for (LocalTime time : times) {
            ZonedDateTime candidate = here.toLocalDate().atTime(time).atZone(zone);
            if (!candidate.toInstant().isBefore(now)) {
                return candidate.toInstant();
            }
        }
        return here.toLocalDate()
                .plusDays(1)
                .atTime(times.getFirst())
                .atZone(zone)
                .toInstant();
    }
}
