package com.uxplima.crates.domain.envoy;

import java.util.List;
import java.util.Objects;

import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.draw.RandomSource;

public record EnvoyArea(String world, int centreX, int centreZ, int radius, List<WorldPosition> places) {

    public EnvoyArea {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(places, "places");
        places = List.copyOf(places);
        if (world.isBlank()) {
            throw new IllegalArgumentException("an envoy names the world its crates land in");
        }
        if (places.isEmpty() && radius < 1) {
            throw new IllegalArgumentException(
                    "an envoy with no written places needs a radius, and this one has " + radius);
        }
    }

    public boolean isWritten() {
        return !places.isEmpty();
    }

    public List<WorldPosition> pick(int wanted, RandomSource random) {
        Objects.requireNonNull(random, "random");
        if (wanted < 1) {
            return List.of();
        }
        if (isWritten()) {
            List<WorldPosition> shuffled = new java.util.ArrayList<>(places);
            random.shuffle(shuffled);
            return List.copyOf(shuffled.subList(0, Math.min(wanted, shuffled.size())));
        }
        List<WorldPosition> found = new java.util.ArrayList<>(wanted);
        for (int at = 0; at < wanted; at++) {
            double distance = radius * Math.sqrt(random.next());
            double angle = random.next() * 2 * Math.PI;
            int x = centreX + (int) Math.round(distance * Math.cos(angle));
            int z = centreZ + (int) Math.round(distance * Math.sin(angle));
            found.add(new WorldPosition(world, x, 0, z));
        }
        return List.copyOf(found);
    }
}
