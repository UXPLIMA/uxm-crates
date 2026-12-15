package com.uxplima.crates.domain.draw;

import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@FunctionalInterface
public interface RandomSource {

    double next();

    default void shuffle(java.util.List<?> items) {
        Objects.requireNonNull(items, "items");
        for (int at = items.size() - 1; at > 0; at--) {
            swap(items, at, (int) (next() * (at + 1)));
        }
    }

    private static <T> void swap(java.util.List<T> items, int one, int other) {
        items.set(one, items.set(other, items.get(one)));
    }

    static RandomSource shared() {
        return () -> ThreadLocalRandom.current().nextDouble();
    }

    static RandomSource seeded(long seed) {
        Random random = new Random(seed);
        return random::nextDouble;
    }

    static RandomSource of(double... values) {
        Objects.requireNonNull(values, "values");
        if (values.length == 0) {
            throw new IllegalArgumentException("a fixed random source needs at least one value");
        }
        double[] copy = values.clone();
        int[] at = {0};
        return () -> {
            double value = copy[at[0] % copy.length];
            at[0]++;
            return value;
        };
    }
}
