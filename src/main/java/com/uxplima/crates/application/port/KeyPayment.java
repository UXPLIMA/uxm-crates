package com.uxplima.crates.application.port;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.domain.key.KeyRequirement;

public interface KeyPayment {

    record Spent(UUID player, KeyRequirement requirement, int physical, int virtual) {

        public Spent {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(requirement, "requirement");
            if (physical < 0 || virtual < 0) {
                throw new IllegalArgumentException("a spend is never negative, got: " + physical + " and " + virtual);
            }
        }

        public int total() {
            return physical + virtual;
        }
    }

    int available(UUID player, KeyRequirement requirement);

    Optional<Spent> take(UUID player, KeyRequirement requirement, String source);

    void refund(Spent spent, String source);
}
