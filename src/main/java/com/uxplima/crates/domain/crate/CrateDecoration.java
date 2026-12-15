package com.uxplima.crates.domain.crate;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.Localised;

public record CrateDecoration(List<Localised> hologramLines, Optional<String> idleEffect, HologramStyle hologram) {

    public CrateDecoration(List<Localised> hologramLines, Optional<String> idleEffect) {
        this(hologramLines, idleEffect, HologramStyle.plain());
    }

    public CrateDecoration {
        Objects.requireNonNull(hologramLines, "hologramLines");
        Objects.requireNonNull(idleEffect, "idleEffect");
        Objects.requireNonNull(hologram, "hologram");
        hologramLines = List.copyOf(hologramLines);
        if (idleEffect.isPresent() && idleEffect.get().isBlank()) {
            throw new IllegalArgumentException("an idle effect names an animation file, and this one is blank");
        }
    }

    public static CrateDecoration none() {
        return new CrateDecoration(List.of(), Optional.empty(), HologramStyle.plain());
    }

    public boolean isEmpty() {
        return hologramLines.isEmpty() && idleEffect.isEmpty();
    }
}
