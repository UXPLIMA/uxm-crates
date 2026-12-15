package com.uxplima.crates.application;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.application.port.PlayerActivity;
import com.uxplima.crates.application.port.PurgeStore;

public final class PurgeQuietPlayers {

    public static final int BATCH = 200;

    private final PlayerActivity activity;
    private final PurgeStore store;
    private final Clock clock;

    public PurgeQuietPlayers(PlayerActivity activity, PurgeStore store, Clock clock) {
        this.activity = Objects.requireNonNull(activity, "activity");
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public record Swept(int players, int rows) {}

    public Swept sweep(Duration after) {
        Objects.requireNonNull(after, "after");
        if (after.isZero() || after.isNegative()) {
            throw new IllegalArgumentException("a purge waits a positive length of time, got: " + after);
        }
        List<UUID> quiet = activity.notSeenSince(clock.instant().minus(after), BATCH);
        if (quiet.isEmpty()) {
            return new Swept(0, 0);
        }
        List<UUID> forgettable = store.forgettable(quiet);
        if (forgettable.isEmpty()) {
            return new Swept(0, 0);
        }
        return new Swept(forgettable.size(), store.forget(forgettable));
    }
}
