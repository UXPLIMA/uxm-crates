package com.uxplima.crates.domain.crate;

import java.util.List;
import java.util.Objects;

public record CrateEffects(List<String> open, List<String> win) {

    public CrateEffects {
        open = List.copyOf(Objects.requireNonNull(open, "open"));
        win = List.copyOf(Objects.requireNonNull(win, "win"));
    }

    public static CrateEffects none() {
        return new CrateEffects(List.of(), List.of());
    }
}
