package com.uxplima.crates.domain.animation;

public enum Reveal {
    INVENTORY_REEL,

    INVENTORY_TURN,

    WINDOW,

    WORLD_ORBIT,

    WORLD_PILLAR,

    IMMEDIATE;

    public boolean isDrawnInAWindow() {
        return this == INVENTORY_REEL || this == INVENTORY_TURN || this == WINDOW || this == IMMEDIATE;
    }
}
