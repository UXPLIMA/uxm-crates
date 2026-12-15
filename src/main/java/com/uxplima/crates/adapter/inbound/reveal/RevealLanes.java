package com.uxplima.crates.adapter.inbound.reveal;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.uxplima.crates.domain.crate.WorldPosition;

public final class RevealLanes {

    private static final double SPACING = 0.9;

    private static final double ANGLE = Math.PI / 3;

    private final ConcurrentHashMap<String, AtomicInteger> running = new ConcurrentHashMap<>();

    public int take(WorldPosition at) {
        Objects.requireNonNull(at, "at");
        return running.computeIfAbsent(at.written(), position -> new AtomicInteger())
                .getAndIncrement();
    }

    public void release(WorldPosition at) {
        Objects.requireNonNull(at, "at");
        running.computeIfPresent(at.written(), (position, count) -> count.decrementAndGet() > 0 ? count : null);
    }

    public int runningAt(WorldPosition at) {
        Objects.requireNonNull(at, "at");
        AtomicInteger count = running.get(at.written());
        return count == null ? 0 : count.get();
    }

    public static double offsetX(int lane) {
        return lane == 0 ? 0 : Math.cos(lane * ANGLE) * SPACING;
    }

    public static double offsetZ(int lane) {
        return lane == 0 ? 0 : Math.sin(lane * ANGLE) * SPACING;
    }
}
