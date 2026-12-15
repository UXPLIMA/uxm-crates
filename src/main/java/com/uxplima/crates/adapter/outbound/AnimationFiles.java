package com.uxplima.crates.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.uxplima.crates.adapter.inbound.reveal.Paths;
import com.uxplima.crates.adapter.inbound.reveal.RevealEasing;
import com.uxplima.crates.application.port.AnimationCatalog;
import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.crates.domain.animation.Path3;
import com.uxplima.crates.domain.animation.Reveal;
import com.uxplima.crates.domain.animation.WindowDesign;
import com.uxplima.crates.domain.animation.WindowLane;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class AnimationFiles implements AnimationCatalog {

    private static final String SUFFIX = ".conf";
    private static final Duration DEFAULT_DURATION = Duration.ofSeconds(3);
    private static final Duration DEFAULT_FRAME = Duration.ofMillis(100);

    private static final double DEFAULT_SPREAD = 0.8;

    private static final double DEFAULT_RISE = 1.2;

    private final Path folder;
    private final Consumer<String> problems;

    private volatile Map<String, Animation> animations = Map.of();

    public AnimationFiles(Path folder, Consumer<String> problems) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    private Optional<Path3> path(ConfigurationNode node) {
        Optional<Path3> written = Path3.of(
                node.node("x").getString(""),
                node.node("y").getString(""),
                node.node("z").getString(""));
        if (written.isEmpty()) {
            return Optional.empty();
        }
        try {
            Paths.at(written.get(), 0, 1, 0, 0);
            return written;
        } catch (RuntimeException unreadable) {
            problems.accept("the path of " + node.parent().key() + " does not read: " + unreadable.getMessage());
            return Optional.empty();
        }
    }

    private String easing(String id, String name) {
        if (RevealEasing.named(name).isEmpty()) {
            problems.accept("the animation " + id + " names the curve \"" + name
                    + "\", which is not one the plugin knows, so it plays at an even pace. Write linear, ease-in,"
                    + " ease-out, ease-in-out, or a curve such as sine-in-out.");
        }
        return name;
    }

    public void reload() {
        Map<String, Animation> found = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) {
            animations = Map.of();
            return;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(SUFFIX))
                    .sorted()
                    .toList()) {
                readOne(file).ifPresent(animation -> found.put(animation.id(), animation));
            }
        } catch (IOException unreadable) {
            problems.accept("the animations folder at " + folder + " could not be listed: " + unreadable.getMessage());
        }
        animations = Collections.unmodifiableMap(found);
    }

    @Override
    public Optional<Animation> find(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(animations.get(id));
    }

    @Override
    public List<Animation> all() {
        return List.copyOf(animations.values());
    }

    private Optional<Animation> readOne(Path file) {
        String fileName = file.getFileName().toString();
        String id = fileName.substring(0, fileName.length() - SUFFIX.length());
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            Optional<WindowDesign> window = window(id, root.node("window"));
            return Optional.of(new Animation(
                    id,
                    drawable(id, reveal(id, root.node("reveal").getString("")), window, root),
                    millis(root.node("duration-ms").getLong(DEFAULT_DURATION.toMillis())),
                    millis(root.node("frame-ms").getLong(DEFAULT_FRAME.toMillis())),
                    easing(id, root.node("easing").getString("ease-out")),
                    RewardFiles.strings(root.node("decoys")),
                    root.node("tick-sound").getString(""),
                    root.node("reveal-sound").getString(""),
                    drawable(id, windowReveal(id, root.node("bedrock-fallback").getString("")), window, root),
                    Math.max(0, root.node("spread").getDouble(DEFAULT_SPREAD)),
                    root.node("rise").getDouble(DEFAULT_RISE),
                    path(root.node("path")),
                    window));
        } catch (RuntimeException | org.spongepowered.configurate.ConfigurateException unreadable) {
            problems.accept("the animation file " + file + " could not be read: " + unreadable.getMessage());
            return Optional.empty();
        }
    }

    private Optional<WindowDesign> window(String id, ConfigurationNode node) {
        if (node.virtual()) {
            return Optional.empty();
        }
        try {
            WindowDesign design = WindowFiles.read(node);
            for (WindowLane lane : design.lanes()) {
                if (!lane.easing().isBlank()) {
                    easing(id, lane.easing());
                }
            }
            return Optional.of(design);
        } catch (RuntimeException unreadable) {
            problems.accept("the window of the animation " + id + " does not read, so it plays the reel: "
                    + unreadable.getMessage());
            return Optional.empty();
        }
    }

    private Reveal drawable(String id, Reveal reveal, Optional<WindowDesign> window, ConfigurationNode root) {
        if (reveal != Reveal.WINDOW || window.isPresent()) {
            return reveal;
        }
        if (root.node("window").virtual()) {
            problems.accept("the animation " + id + " plays its own window and has no window block, so it plays"
                    + " the reel.");
        }
        return Reveal.INVENTORY_REEL;
    }

    private static Duration millis(long written) {
        return Duration.ofMillis(Math.max(1, written));
    }

    private Reveal reveal(String id, String written) {
        if (written.isBlank()) {
            return Reveal.INVENTORY_REEL;
        }
        for (Reveal candidate : Reveal.values()) {
            if (candidate.name().equalsIgnoreCase(written.trim().replace('-', '_'))) {
                return candidate;
            }
        }
        problems.accept("the animation " + id + " names the reveal \"" + written + "\", which is not one the"
                + " plugin knows, so it plays the reel.");
        return Reveal.INVENTORY_REEL;
    }

    private Reveal windowReveal(String id, String written) {
        Reveal named = reveal(id, written);
        if (named.isDrawnInAWindow()) {
            return named;
        }
        problems.accept("the fallback " + written.toLowerCase(Locale.ROOT)
                + " is drawn in the world, and a Bedrock client cannot draw it either. The reel is used.");
        return Reveal.INVENTORY_REEL;
    }
}
