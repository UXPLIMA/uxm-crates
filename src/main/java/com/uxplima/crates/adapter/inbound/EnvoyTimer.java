package com.uxplima.crates.adapter.inbound;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.crates.adapter.outbound.EnvoyFiles;
import com.uxplima.crates.domain.envoy.Envoy;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class EnvoyTimer {

    private static final Duration BEAT = Duration.ofSeconds(20);

    private final EnvoyFiles envoys;
    private final EnvoyRuns runs;
    private final Scheduler scheduler;
    private final Clock clock;
    private final ZoneId zone;

    private final Map<String, Instant> lastRun = new ConcurrentHashMap<>();

    private @org.jspecify.annotations.Nullable TaskHandle beat;

    public EnvoyTimer(EnvoyFiles envoys, EnvoyRuns runs, Scheduler scheduler, Clock clock, ZoneId zone) {
        this.envoys = Objects.requireNonNull(envoys, "envoys");
        this.runs = Objects.requireNonNull(runs, "runs");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    public void start() {
        stop();
        this.beat = scheduler.globalTimer(BEAT, BEAT, handle -> tick());
    }

    public void stop() {
        TaskHandle running = beat;
        if (running != null) {
            running.cancel();
            beat = null;
        }
    }

    public Optional<Duration> waitFor(String id) {
        return envoys.find(id)
                .flatMap(envoy ->
                        envoy.schedule().waitFrom(clock.instant(), Optional.ofNullable(lastRun.get(id)), zone));
    }

    public void ran(String id) {
        lastRun.put(Objects.requireNonNull(id, "id"), clock.instant());
    }

    private void tick() {
        Instant now = clock.instant();
        for (Envoy envoy : envoys.all()) {
            if (envoy.schedule().isManual() || runs.isRunning(envoy.id())) {
                continue;
            }
            Optional<Instant> due = envoy.schedule().nextAfter(now, Optional.ofNullable(lastRun.get(envoy.id())), zone);
            if (due.isPresent() && !due.get().isAfter(now) && runs.start(envoy.id())) {
                ran(envoy.id());
            }
        }
    }
}
