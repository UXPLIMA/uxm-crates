package com.uxplima.crates.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyCrafting;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.crates.domain.key.KeyMenu;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;

public final class KeyFiles implements KeyCatalog {

    private static final String SUFFIX = ".conf";
    private static final String DEFAULT_MATERIAL = "TRIPWIRE_HOOK";

    private final Path folder;
    private final Consumer<String> problems;

    private volatile Map<KeyId, KeyDefinition> keys = Map.of();

    public KeyFiles(Path folder, Consumer<String> problems) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public void reload() {
        Map<KeyId, KeyDefinition> found = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) {
            keys = Map.of();
            return;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(SUFFIX))
                    .sorted()
                    .toList()) {
                readOne(file).ifPresent(key -> found.put(key.id(), key));
            }
        } catch (IOException unreadable) {
            problems.accept("the keys folder at " + folder + " could not be listed: " + unreadable.getMessage());
        }
        keys = Collections.unmodifiableMap(found);
    }

    @Override
    public Optional<KeyDefinition> find(KeyId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(keys.get(id));
    }

    @Override
    public List<KeyDefinition> all() {
        return List.copyOf(keys.values());
    }

    private Optional<KeyDefinition> readOne(Path file) {
        String fileName = file.getFileName().toString();
        String id = fileName.substring(0, fileName.length() - SUFFIX.length());
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            ItemSpec item = ItemSpecs.read(root.node("item")).orElseGet(() -> ItemSpec.of(DEFAULT_MATERIAL, 1));
            return Optional.of(new KeyDefinition(
                    new KeyId(id),
                    ContentText.read(root.node("name"), id),
                    item,
                    root.node("tradeable").getBoolean(false),
                    crafting(root.node("crafting")),
                    menuOf(root.node("menu"))));
        } catch (RuntimeException | org.spongepowered.configurate.ConfigurateException unreadable) {
            problems.accept("the key file " + file + " could not be read: " + unreadable.getMessage());
            return Optional.empty();
        }
    }

    private static KeyMenu menuOf(ConfigurationNode node) throws SerializationException {
        if (node.virtual() || node.empty()) {
            return KeyMenu.plain();
        }
        return new KeyMenu(
                node.node("order").getInt(KeyMenu.DEFAULT_ORDER),
                node.node("hidden").getBoolean(false),
                node.node("click", "left").getList(String.class, List.of()),
                node.node("click", "right").getList(String.class, List.of()),
                ContentText.readLines(node.node("store")));
    }

    private static KeyCrafting crafting(ConfigurationNode node) throws SerializationException {
        if (node.virtual() || node.empty()) {
            return KeyCrafting.none();
        }
        return new KeyCrafting(
                node.node("enabled").getBoolean(false),
                node.node("shapeless").getBoolean(false),
                node.node("amount").getInt(1),
                node.node("permission").getString(""),
                node.node("recipe").getList(String.class, List.of()));
    }
}
