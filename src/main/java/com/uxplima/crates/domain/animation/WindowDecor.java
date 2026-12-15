package com.uxplima.crates.domain.animation;

import java.util.List;
import java.util.Objects;

public record WindowDecor(String material, List<Integer> slots) {

    public WindowDecor {
        Objects.requireNonNull(material, "material");
        slots = List.copyOf(Objects.requireNonNull(slots, "slots"));
    }
}
