package com.uxplima.crates.domain.reward;

import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

import com.uxplima.crates.domain.Localised;

public record Rarity(
        String id, Localised name, String colourRole, int order, OptionalDouble weight, List<String> effects) {

    public Rarity(String id, Localised name, String colourRole, int order) {
        this(id, name, colourRole, order, OptionalDouble.empty());
    }

    public Rarity(String id, Localised name, String colourRole, int order, OptionalDouble weight) {
        this(id, name, colourRole, order, weight, List.of());
    }

    public Rarity {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(colourRole, "colourRole");
        effects = List.copyOf(Objects.requireNonNull(effects, "effects"));
        if (id.isBlank()) {
            throw new IllegalArgumentException("a rarity id must not be blank");
        }
        if (colourRole.isBlank()) {
            throw new IllegalArgumentException("a rarity colour must name a theme role, got a blank value");
        }
        Objects.requireNonNull(weight, "weight");
        if (weight.isPresent() && (!Double.isFinite(weight.getAsDouble()) || weight.getAsDouble() < 0)) {
            throw new IllegalArgumentException(
                    "a rarity weight is a finite number at or above zero, got: " + weight.getAsDouble());
        }
    }

    public boolean atLeast(int threshold) {
        return order >= threshold;
    }
}
