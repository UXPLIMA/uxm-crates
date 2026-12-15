package com.uxplima.crates.domain.envoy;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.Localised;

public record Envoy(
        String id,
        Localised name,
        CrateId crate,
        EnvoyArea area,
        EnvoySchedule schedule,
        int drops,
        Duration lifetime,
        List<String> onStart,
        List<String> onCollect,
        List<String> onEnd,
        List<Localised> hologram) {

    public static final int DEFAULT_DROPS = 8;

    public static final Duration DEFAULT_LIFETIME = Duration.ofMinutes(10);

    public Envoy {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(schedule, "schedule");
        onStart = List.copyOf(onStart);
        onCollect = List.copyOf(onCollect);
        onEnd = List.copyOf(onEnd);
        hologram = List.copyOf(hologram);
        if (drops < 1) {
            throw new IllegalArgumentException("an envoy drops at least one crate, and this one drops " + drops);
        }
        if (lifetime.isNegative() || lifetime.isZero()) {
            throw new IllegalArgumentException("an envoy crate stays for a while, and this one stays " + lifetime);
        }
    }
}
