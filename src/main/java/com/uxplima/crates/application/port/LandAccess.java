package com.uxplima.crates.application.port;

import java.util.UUID;

import com.uxplima.crates.domain.crate.WorldPosition;

public interface LandAccess {

    boolean active();

    boolean mayPlace(UUID player, WorldPosition position);

    boolean mayOpen(UUID player, WorldPosition position);
}
