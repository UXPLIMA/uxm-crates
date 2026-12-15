package com.uxplima.crates.domain.crate;

import java.util.Objects;
import java.util.OptionalInt;

public record BulkRule(OptionalInt cap, Announce announce) {

    public enum Announce {
        EACH,

        ONCE,

        NEVER
    }

    private static final BulkRule SERVERS = new BulkRule(OptionalInt.empty(), Announce.ONCE);

    public BulkRule {
        Objects.requireNonNull(cap, "cap");
        Objects.requireNonNull(announce, "announce");
        if (cap.isPresent() && cap.getAsInt() < 1) {
            throw new IllegalArgumentException(
                    "a bulk cap opens at least one crate, and this one is " + cap.getAsInt());
        }
    }

    public static BulkRule serverDefault() {
        return SERVERS;
    }

    public int capOr(int serverCap) {
        return cap.orElse(Math.max(1, serverCap));
    }
}
