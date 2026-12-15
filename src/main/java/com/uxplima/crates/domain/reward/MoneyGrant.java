package com.uxplima.crates.domain.reward;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public record MoneyGrant(String backend, BigDecimal amount) {

    private static final Pattern SPACES = Pattern.compile("\\s+");

    public MoneyGrant {
        Objects.requireNonNull(backend, "backend");
        Objects.requireNonNull(amount, "amount");
        backend = backend.strip();
        if (backend.isBlank()) {
            throw new IllegalArgumentException("a money grant names the economy it is paid in");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("a money grant pays more than nothing, got: " + amount);
        }
    }

    public static MoneyGrant parse(String written) {
        Objects.requireNonNull(written, "written");
        List<String> parts = List.of(SPACES.split(written.strip()));
        if (parts.size() != 2) {
            throw new IllegalArgumentException(
                    "a money grant is written as the economy, a space, and the amount. Got: " + written);
        }
        try {
            return new MoneyGrant(parts.get(0), new BigDecimal(parts.get(1)));
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException("a money grant's amount is a number, got: " + parts.get(1), notANumber);
        }
    }
}
