package com.uxplima.crates.adapter.outbound;

import java.util.Optional;

public interface CurrencyCheck {

    Optional<String> problemInCost(String line);

    Optional<String> problemInRequirement(String line);

    static CurrencyCheck none() {
        return new CurrencyCheck() {

            @Override
            public Optional<String> problemInCost(String line) {
                return Optional.empty();
            }

            @Override
            public Optional<String> problemInRequirement(String line) {
                return Optional.empty();
            }
        };
    }
}
