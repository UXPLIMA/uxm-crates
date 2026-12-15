package com.uxplima.crates.domain.reroll;

import java.util.Objects;

public record RerollPrice(String currency, String amount, int maximum) {

    public RerollPrice {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(amount, "amount");
        if (maximum < 0) {
            throw new IllegalArgumentException("a reroll cap is never negative, got: " + maximum);
        }
    }

    public static RerollPrice free() {
        return new RerollPrice("", "", 0);
    }

    public boolean isFree() {
        return currency.isBlank() || amount.isBlank();
    }

    public boolean allows(int boughtAlready) {
        return !isFree() && (maximum == 0 || boughtAlready < maximum);
    }
}
