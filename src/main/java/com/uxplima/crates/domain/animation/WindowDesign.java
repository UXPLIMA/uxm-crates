package com.uxplima.crates.domain.animation;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public record WindowDesign(int rows, List<WindowDecor> decor, List<WindowLane> lanes) {

    private static final int ROW = 9;
    private static final int MOST_ROWS = 6;

    private static final List<Integer> MIDDLE_ROW = List.of(9, 10, 11, 12, 13, 14, 15, 16, 17);

    private static final int CENTRE = 13;
    private static final List<Integer> POINTER_SLOTS = List.of(4, 22);

    public WindowDesign {
        decor = List.copyOf(Objects.requireNonNull(decor, "decor"));
        lanes = List.copyOf(Objects.requireNonNull(lanes, "lanes"));
        if (rows < 1 || rows > MOST_ROWS) {
            throw new IllegalArgumentException("a window has one to six rows, got: " + rows);
        }
        int size = rows * ROW;
        for (WindowDecor pane : decor) {
            requireInside(pane.slots(), size);
        }
        for (WindowLane lane : lanes) {
            requireInside(lane.slots(), size);
        }
        long winning = lanes.stream().filter(lane -> lane.winSlot().isPresent()).count();
        if (winning != 1) {
            throw new IllegalArgumentException(
                    "exactly one lane names a win-slot, the slot the reward lands in; this window has " + winning);
        }
    }

    public int size() {
        return rows * ROW;
    }

    public WindowLane winningLane() {
        return lanes.stream()
                .filter(lane -> lane.winSlot().isPresent())
                .findFirst()
                .orElseThrow();
    }

    public static WindowDesign reel(String pointer) {
        return middle(MIDDLE_ROW, pointer);
    }

    public static WindowDesign turn(String pointer) {
        return middle(List.of(CENTRE), pointer);
    }

    private static WindowDesign middle(List<Integer> slots, String pointer) {
        Objects.requireNonNull(pointer, "pointer");
        List<WindowDecor> decor = new ArrayList<>();
        if (!pointer.isBlank()) {
            decor.add(new WindowDecor(pointer, POINTER_SLOTS));
        }
        WindowLane lane = new WindowLane(
                slots, LaneMode.SCROLL, List.of(), OptionalInt.of(CENTRE), Duration.ZERO, Optional.empty(), "");
        return new WindowDesign(3, decor, List.of(lane));
    }

    private static void requireInside(List<Integer> slots, int size) {
        for (int slot : slots) {
            if (slot < 0 || slot >= size) {
                throw new IllegalArgumentException(
                        "slot " + slot + " is outside a window of " + size + " slots (0 to " + (size - 1) + ")");
            }
        }
    }
}
