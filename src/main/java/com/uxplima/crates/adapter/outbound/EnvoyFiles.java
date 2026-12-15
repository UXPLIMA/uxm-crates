package com.uxplima.crates.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.envoy.Envoy;
import com.uxplima.crates.domain.envoy.EnvoyArea;
import com.uxplima.crates.domain.envoy.EnvoySchedule;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class EnvoyFiles {

    private static final String SUFFIX = ".conf";

    private final Path folder;
    private final Consumer<String> problems;

    private volatile Map<String, Envoy> envoys = Map.of();

    public EnvoyFiles(Path folder, Consumer<String> problems) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public void reload() {
        Map<String, Envoy> found = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) {
            envoys = Map.of();
            return;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(SUFFIX))
                    .sorted()
                    .toList()) {
                readOne(file).ifPresent(envoy -> found.put(envoy.id(), envoy));
            }
        } catch (IOException unreadable) {
            problems.accept("the envoys folder at " + folder + " could not be listed: " + unreadable.getMessage());
        }
        envoys = Collections.unmodifiableMap(found);
    }

    public Optional<Envoy> find(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(envoys.get(id));
    }

    public List<Envoy> all() {
        return List.copyOf(envoys.values());
    }

    private Optional<Envoy> readOne(Path file) {
        String fileName = file.getFileName().toString();
        String id = fileName.substring(0, fileName.length() - SUFFIX.length());
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            return Optional.of(new Envoy(
                    id,
                    ContentText.read(root.node("name"), id),
                    new CrateId(root.node("crate").getString("")),
                    areaOf(root.node("area")),
                    scheduleOf(root.node("schedule")),
                    Math.max(1, root.node("drops").getInt(Envoy.DEFAULT_DROPS)),
                    lifetimeOf(root.node("lifetime-seconds")),
                    RewardFiles.strings(root.node("on-start")),
                    RewardFiles.strings(root.node("on-collect")),
                    RewardFiles.strings(root.node("on-end")),
                    ContentText.readLines(root.node("hologram"))));
        } catch (RuntimeException | org.spongepowered.configurate.ConfigurateException unreadable) {
            problems.accept("the envoy file " + file + " could not be read: " + unreadable.getMessage());
            return Optional.empty();
        }
    }

    private static Duration lifetimeOf(ConfigurationNode node) {
        long seconds = node.getLong(Envoy.DEFAULT_LIFETIME.toSeconds());
        return seconds < 1 ? Envoy.DEFAULT_LIFETIME : Duration.ofSeconds(seconds);
    }

    private static EnvoyArea areaOf(ConfigurationNode node) {
        List<WorldPosition> places = new ArrayList<>();
        for (String written : RewardFiles.strings(node.node("places"))) {
            places.add(WorldPosition.parse(written));
        }
        return new EnvoyArea(
                node.node("world")
                        .getString(places.isEmpty() ? "" : places.getFirst().world()),
                node.node("centre-x").getInt(0),
                node.node("centre-z").getInt(0),
                node.node("radius").getInt(0),
                places);
    }

    private static EnvoySchedule scheduleOf(ConfigurationNode node) {
        List<LocalTime> times = new ArrayList<>();
        for (String written : RewardFiles.strings(node.node("times"))) {
            times.add(LocalTime.parse(written.trim()));
        }
        long every = Math.max(0, node.node("every-seconds").getLong(0));
        return new EnvoySchedule(times, Duration.ofSeconds(every));
    }
}
