package com.uxplima.crates.domain.draw;

import java.util.Objects;

public record DrawRequest(Eligibility eligibility, long openingNumber, boolean noRepeat) {

    public DrawRequest {
        Objects.requireNonNull(eligibility, "eligibility");
        if (openingNumber < 1) {
            throw new IllegalArgumentException("an opening number counts from 1, got: " + openingNumber);
        }
    }

    public static DrawRequest first() {
        return new DrawRequest(Eligibility.everything(), 1, false);
    }
}
