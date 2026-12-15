package com.uxplima.crates.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class SharedRewards {

    private static final String SUFFIX = ".conf";

    public static final String FROM = "from";

    private final Path folder;
    private final Consumer<String> problems;

    private volatile Map<String, ConfigurationNode> rewards = Map.of();

    public SharedRewards(Path folder, Consumer<String> problems) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public void reload() {
        Map<String, ConfigurationNode> found = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) {
            rewards = Map.of();
            return;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(SUFFIX))
                    .sorted()
                    .toList()) {
                readOne(file, found);
            }
        } catch (IOException unreadable) {
            problems.accept("the rewards folder at " + folder + " could not be listed: " + unreadable.getMessage());
        }
        rewards = Map.copyOf(found);
    }

    public Set<String> ids() {
        return rewards.keySet();
    }

    public Optional<ConfigurationNode> find(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(rewards.get(id));
    }

    public ConfigurationNode resolve(ConfigurationNode written) {
        Objects.requireNonNull(written, "written");
        String named = written.node(FROM).getString("");
        if (named.isBlank()) {
            return written;
        }
        ConfigurationNode shared =
                find(named).orElseThrow(() -> new IllegalArgumentException("no shared reward is called " + named));
        ConfigurationNode merged = written.copy();
        merged.mergeFrom(shared);
        merged.removeChild(FROM);
        return merged;
    }

    private void readOne(Path file, Map<String, ConfigurationNode> found) {
        String fileName = file.getFileName().toString();
        String id = fileName.substring(0, fileName.length() - SUFFIX.length());
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            if (!root.node(FROM).virtual()) {
                problems.accept("the shared reward " + id + " names another one, and a shared reward may not");
                return;
            }
            found.put(id, root);
        } catch (RuntimeException | org.spongepowered.configurate.ConfigurateException unreadable) {
            problems.accept("the reward file " + file + " could not be read: " + unreadable.getMessage());
        }
    }
}
