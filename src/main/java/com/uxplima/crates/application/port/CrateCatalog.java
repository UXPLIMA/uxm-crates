package com.uxplima.crates.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.WorldPosition;

public interface CrateCatalog {

    Optional<Crate> find(CrateId id);

    List<Crate> all();

    Optional<Crate> at(WorldPosition position);

    void addPosition(CrateId id, WorldPosition position);

    Optional<CrateId> removePosition(WorldPosition position);
}
