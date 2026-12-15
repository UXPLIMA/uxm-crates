package com.uxplima.crates.adapter.inbound.reveal;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmlib.hologram.Easing;

public final class RevealEasing {

    private RevealEasing() {}

    public static Optional<Easing> named(String name) {
        Objects.requireNonNull(name, "name");
        String key = name.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        return switch (key) {
            case "" -> Optional.of(Easing.LINEAR);
            case "ease-in" -> Optional.of(Easing.CUBIC_IN);
            case "ease-out" -> Optional.of(Easing.CUBIC_OUT);
            case "ease-in-out" -> Optional.of(Easing.CUBIC_IN_OUT);
            default ->
                Arrays.stream(Easing.values())
                        .filter(curve -> curve.name()
                                .toLowerCase(Locale.ROOT)
                                .replace('_', '-')
                                .equals(key))
                        .findFirst();
        };
    }

    public static Easing of(String name) {
        return named(name).orElse(Easing.LINEAR);
    }
}
