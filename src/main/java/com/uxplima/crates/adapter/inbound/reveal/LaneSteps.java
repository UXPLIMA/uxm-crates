package com.uxplima.crates.adapter.inbound.reveal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.animation.WindowLane;
import com.uxplima.crates.domain.draw.RandomSource;

final class LaneSteps {

    private LaneSteps() {}

    static List<List<ItemSpec>> of(
            WindowLane lane, int steps, Supplier<ItemSpec> faces, ItemSpec winner, RandomSource random) {
        int width = lane.slots().size();
        int win =
                lane.winSlot().isPresent() ? lane.slots().indexOf(lane.winSlot().getAsInt()) : -1;
        return switch (lane.mode()) {
            case SCROLL -> scroll(width, steps, faces, winner, win);
            case EACH -> each(width, steps, faces, winner, win);
            case SAME -> same(width, steps, faces, winner, win);
            case RANDOM -> random(width, steps, faces, winner, win, random);
        };
    }

    private static List<List<ItemSpec>> scroll(
            int width, int steps, Supplier<ItemSpec> faces, ItemSpec winner, int win) {
        List<ItemSpec> strip = new ArrayList<>(steps - 1 + width);
        for (int at = 0; at < steps - 1 + width; at++) {
            strip.add(faces.get());
        }
        if (win >= 0) {
            strip.set(steps - 1 + win, winner);
        }
        List<List<ItemSpec>> out = new ArrayList<>(steps);
        for (int step = 0; step < steps; step++) {
            out.add(List.copyOf(strip.subList(step, step + width)));
        }
        return out;
    }

    private static List<List<ItemSpec>> each(int width, int steps, Supplier<ItemSpec> faces, ItemSpec winner, int win) {
        List<List<ItemSpec>> out = new ArrayList<>(steps);
        for (int step = 0; step < steps; step++) {
            List<ItemSpec> row = new ArrayList<>(width);
            for (int slot = 0; slot < width; slot++) {
                row.add(faces.get());
            }
            out.add(row);
        }
        return land(out, winner, win);
    }

    private static List<List<ItemSpec>> same(int width, int steps, Supplier<ItemSpec> faces, ItemSpec winner, int win) {
        List<List<ItemSpec>> out = new ArrayList<>(steps);
        for (int step = 0; step < steps; step++) {
            boolean landing = step == steps - 1 && win >= 0;
            out.add(Collections.nCopies(width, landing ? winner : faces.get()));
        }
        return List.copyOf(out);
    }

    private static List<List<ItemSpec>> random(
            int width, int steps, Supplier<ItemSpec> faces, ItemSpec winner, int win, RandomSource random) {
        List<List<ItemSpec>> out = new ArrayList<>(steps);
        List<ItemSpec> row = new ArrayList<>(width);
        for (int slot = 0; slot < width; slot++) {
            row.add(faces.get());
        }
        out.add(List.copyOf(row));
        for (int step = 1; step < steps; step++) {
            row.set(Math.min(width - 1, (int) (random.next() * width)), faces.get());
            out.add(List.copyOf(row));
        }
        return land(out, winner, win);
    }

    private static List<List<ItemSpec>> land(List<List<ItemSpec>> steps, ItemSpec winner, int win) {
        List<List<ItemSpec>> out = new ArrayList<>(steps.size());
        for (int step = 0; step < steps.size(); step++) {
            List<ItemSpec> row = new ArrayList<>(steps.get(step));
            if (step == steps.size() - 1 && win >= 0) {
                row.set(win, winner);
            }
            out.add(List.copyOf(row));
        }
        return List.copyOf(out);
    }
}
