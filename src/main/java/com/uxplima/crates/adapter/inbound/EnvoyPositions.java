package com.uxplima.crates.adapter.inbound;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.WorldPosition;

public final class EnvoyPositions implements CrateCatalog {

    private final CrateCatalog written;

    private final Map<WorldPosition, CrateId> dropped = new ConcurrentHashMap<>();

    public EnvoyPositions(CrateCatalog written) {
        this.written = Objects.requireNonNull(written, "written");
    }

    public void add(WorldPosition at, CrateId crate) {
        dropped.put(Objects.requireNonNull(at, "at"), Objects.requireNonNull(crate, "crate"));
    }

    public void remove(WorldPosition at) {
        dropped.remove(Objects.requireNonNull(at, "at"));
    }

    public boolean isDropped(WorldPosition at) {
        return dropped.containsKey(Objects.requireNonNull(at, "at"));
    }

    @Override
    public Optional<Crate> find(CrateId id) {
        return written.find(id);
    }

    @Override
    public List<Crate> all() {
        return written.all();
    }

    @Override
    public Optional<Crate> at(WorldPosition position) {
        Objects.requireNonNull(position, "position");
        CrateId here = dropped.get(position);
        return here == null ? written.at(position) : written.find(here);
    }

    @Override
    public void addPosition(CrateId id, WorldPosition position) {
        written.addPosition(id, position);
    }

    @Override
    public Optional<CrateId> removePosition(WorldPosition position) {
        return written.removePosition(position);
    }
}
