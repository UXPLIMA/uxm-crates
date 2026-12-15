package com.uxplima.crates.adapter.inbound;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.outbound.EnvoyFiles;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.CrateShape;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.draw.RandomSource;
import com.uxplima.crates.domain.envoy.Envoy;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class EnvoyRuns {

    private static final int SKY = 8;

    public interface Marks {

        Marks NONE = new Marks() {
            @Override
            public void landed(Envoy envoy, WorldPosition at, Instant endsAt) {}

            @Override
            public void gone(WorldPosition at) {}
        };

        void landed(Envoy envoy, WorldPosition at, Instant endsAt);

        void gone(WorldPosition at);
    }

    private record Drop(WorldPosition at, BlockData replaced) {}

    private final EnvoyFiles envoys;
    private final CrateCatalog crates;
    private final EnvoyPositions positions;
    private final Server server;
    private final Scheduler scheduler;
    private final RandomSource random;
    private final EnvoyEffects effects;
    private final Marks marks;
    private final Clock clock;

    private final Map<String, Running> running = new ConcurrentHashMap<>();

    public EnvoyRuns(
            EnvoyFiles envoys,
            CrateCatalog crates,
            EnvoyPositions positions,
            Server server,
            Scheduler scheduler,
            RandomSource random,
            EnvoyEffects effects,
            Marks marks,
            Clock clock) {
        this.envoys = Objects.requireNonNull(envoys, "envoys");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.positions = Objects.requireNonNull(positions, "positions");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.random = Objects.requireNonNull(random, "random");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.marks = Objects.requireNonNull(marks, "marks");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public boolean isRunning(String id) {
        return running.containsKey(Objects.requireNonNull(id, "id"));
    }

    public List<String> runningNow() {
        return List.copyOf(running.keySet());
    }

    public boolean start(String id) {
        Optional<Envoy> found = envoys.find(id);
        if (found.isEmpty() || running.containsKey(id)) {
            return false;
        }
        Envoy envoy = found.get();
        Optional<Crate> crate = crates.find(envoy.crate());
        World world = server.getWorld(envoy.area().world());
        if (crate.isEmpty() || world == null) {
            return false;
        }
        Running run = new Running(envoy, materialOf(crate.get()));
        running.put(id, run);
        run.begin(world);
        return true;
    }

    public boolean stop(String id) {
        Running run = running.remove(Objects.requireNonNull(id, "id"));
        if (run == null) {
            return false;
        }
        run.end();
        return true;
    }

    public void stopAll() {
        for (String id : List.copyOf(running.keySet())) {
            stop(id);
        }
    }

    public void collected(Player player, WorldPosition at) {
        for (Running run : running.values()) {
            if (run.take(at)) {
                effects.onCollect(player, run.envoy);
                if (run.isEmpty()) {
                    stop(run.envoy.id());
                }
                return;
            }
        }
    }

    private static Material materialOf(Crate crate) {
        if (crate.shape() instanceof CrateShape.Block block) {
            Material named = Material.matchMaterial(block.material());
            if (named != null && named.isBlock()) {
                return named;
            }
        }
        return Material.CHEST;
    }

    private final class Running {

        private final Envoy envoy;
        private final Material material;
        private final Map<WorldPosition, Drop> down = new LinkedHashMap<>();
        private @org.jspecify.annotations.Nullable TaskHandle expiry;
        private Instant endsAt = Instant.MAX;

        private Running(Envoy envoy, Material material) {
            this.envoy = envoy;
            this.material = material;
        }

        private void begin(World world) {
            Duration lifetime = envoy.lifetime();
            this.endsAt = clock.instant().plus(lifetime);
            for (WorldPosition wanted : envoy.area().pick(envoy.drops(), random)) {
                Location landing = landingFor(world, wanted);
                scheduler.region(landing, () -> place(landing));
            }
            effects.onStart(envoy);
            this.expiry = scheduler.globalLater(lifetime, () -> stop(envoy.id()));
        }

        private void place(Location landing) {
            Block block = landing.getBlock();
            WorldPosition at = CrateFlow.positionOf(landing);
            synchronized (down) {
                if (down.containsKey(at)) {
                    return;
                }
                down.put(at, new Drop(at, block.getBlockData().clone()));
            }
            block.setBlockData(material.createBlockData(), false);
            positions.add(at, envoy.crate());
            marks.landed(envoy, at, endsAt);
        }

        private boolean take(WorldPosition at) {
            Drop taken;
            synchronized (down) {
                taken = down.remove(at);
            }
            if (taken == null) {
                return false;
            }
            restore(taken);
            return true;
        }

        private boolean isEmpty() {
            synchronized (down) {
                return down.isEmpty();
            }
        }

        private void end() {
            TaskHandle scheduled = expiry;
            if (scheduled != null) {
                scheduled.cancel();
                expiry = null;
            }
            List<Drop> left;
            synchronized (down) {
                left = new ArrayList<>(down.values());
                down.clear();
            }
            for (Drop drop : left) {
                restore(drop);
            }
            effects.onEnd(envoy);
        }

        private void restore(Drop drop) {
            positions.remove(drop.at());
            marks.gone(drop.at());
            Optional<Location> where = locationOf(drop.at());
            where.ifPresent(location -> scheduler.region(location, () -> {
                if (location.getBlock().getType() == material) {
                    location.getBlock().setBlockData(drop.replaced(), false);
                }
            }));
        }
    }

    private Location landingFor(World world, WorldPosition wanted) {
        if (wanted.y() != 0) {
            return new Location(world, wanted.x(), wanted.y(), wanted.z());
        }
        int ground = world.getHighestBlockYAt(wanted.x(), wanted.z());
        return new Location(world, wanted.x(), Math.min(world.getMaxHeight() - SKY, ground + 1), wanted.z());
    }

    private Optional<Location> locationOf(WorldPosition at) {
        World world = server.getWorld(at.world());
        return world == null ? Optional.empty() : Optional.of(new Location(world, at.x(), at.y(), at.z()));
    }
}
