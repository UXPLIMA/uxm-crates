package com.uxplima.crates.domain.key;

import java.util.List;
import java.util.Objects;

import com.uxplima.crates.domain.Localised;

public record KeyMenu(int order, boolean hidden, List<String> onLeft, List<String> onRight, List<Localised> store) {

    public static final int DEFAULT_ORDER = 1000;

    private static final KeyMenu PLAIN = new KeyMenu(DEFAULT_ORDER, false, List.of(), List.of(), List.of());

    public KeyMenu {
        onLeft = List.copyOf(onLeft);
        onRight = List.copyOf(onRight);
        store = List.copyOf(store);
        Objects.requireNonNull(onLeft, "onLeft");
    }

    public static KeyMenu plain() {
        return PLAIN;
    }

    public List<String> onClick(boolean right) {
        return right ? onRight : onLeft;
    }

    public boolean hasStoreLine() {
        return !store.isEmpty();
    }
}
