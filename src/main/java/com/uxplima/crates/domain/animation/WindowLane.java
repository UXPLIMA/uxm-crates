package com.uxplima.crates.domain.animation;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public record WindowLane(
        List<Integer> slots,
        LaneMode mode,
        List<String> materials,
        OptionalInt winSlot,
        Duration start,
        Optional<Duration> end,
        String easing) {

    public WindowLane {
        slots = List.copyOf(Objects.requireNonNull(slots, "slots"));
        Objects.requireNonNull(mode, "mode");
        materials = List.copyOf(Objects.requireNonNull(materials, "materials"));
        Objects.requireNonNull(winSlot, "winSlot");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        Objects.requireNonNull(easing, "easing");
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("a lane moves through at least one slot");
        }
        if (new HashSet<>(slots).size() != slots.size()) {
            throw new IllegalArgumentException("a lane names each of its slots once, got: " + slots);
        }
        if (start.isNegative()) {
            throw new IllegalArgumentException("a lane starts at zero or later, got: " + start.toMillis());
        }
        if (end.isPresent() && end.get().compareTo(start) <= 0) {
            throw new IllegalArgumentException(
                    "a lane's end comes after its start, got end " + end.get().toMillis() + " ms");
        }
        if (winSlot.isPresent() && !slots.contains(winSlot.getAsInt())) {
            throw new IllegalArgumentException(
                    "the win-slot " + winSlot.getAsInt() + " is not one of the lane's own slots " + slots);
        }
    }

    public boolean showsRewards() {
        return materials.isEmpty();
    }
}
