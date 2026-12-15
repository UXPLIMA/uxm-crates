package com.uxplima.crates.adapter.outbound;

import java.util.concurrent.ThreadLocalRandom;

final class Ids {

    private Ids() {}

    static long next() {
        long value = ThreadLocalRandom.current().nextLong();
        return value == Long.MIN_VALUE ? 1 : Math.abs(value);
    }
}
