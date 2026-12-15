package com.uxplima.crates.domain.crate;

public record BroadcastRule(boolean enabled, int rarityThreshold) {

    public static BroadcastRule silent() {
        return new BroadcastRule(false, Integer.MAX_VALUE);
    }

    public boolean covers(int rarityOrder) {
        return enabled && rarityOrder >= rarityThreshold;
    }
}
