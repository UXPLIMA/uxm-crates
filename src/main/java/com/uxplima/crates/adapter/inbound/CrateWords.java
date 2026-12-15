package com.uxplima.crates.adapter.inbound;

import java.util.Objects;

import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.domain.key.KeyMovement;

public final class CrateWords {

    private CrateWords() {}

    public static Keys of(KeyMovement movement) {
        return switch (Objects.requireNonNull(movement, "movement")) {
            case GRANT -> Keys.WORD_MOVEMENT_GRANT;
            case SPEND -> Keys.WORD_MOVEMENT_SPEND;
            case TRANSFER -> Keys.WORD_MOVEMENT_TRANSFER;
            case RESET -> Keys.WORD_MOVEMENT_RESET;
        };
    }
}
