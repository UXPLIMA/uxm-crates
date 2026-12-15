package com.uxplima.crates.domain.crate;

import java.util.List;
import java.util.Objects;

public sealed interface CrateShape {

    record Block(String material, List<WorldPosition> positions) implements CrateShape {

        public Block {
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(positions, "positions");
            if (material.isBlank()) {
                throw new IllegalArgumentException("a block crate must name a material");
            }
            positions = List.copyOf(positions);
        }
    }

    record Menu() implements CrateShape {}
}
