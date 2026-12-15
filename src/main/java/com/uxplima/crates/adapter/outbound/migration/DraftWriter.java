package com.uxplima.crates.adapter.outbound.migration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class DraftWriter {

    private static final String GROUP = "loot";

    private static final String SUFFIX = ".conf";

    private final Path crates;
    private final Path keys;
    private final Consumer<String> problems;

    public DraftWriter(Path crates, Path keys, Consumer<String> problems) {
        this.crates = Objects.requireNonNull(crates, "crates");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public boolean write(CrateDraft crate, String from) {
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(from, "from");
        if (crate.rewards().isEmpty()) {
            return false;
        }
        return save(crates.resolve(crate.id() + SUFFIX), from, root -> writeCrate(root, crate));
    }

    public boolean write(KeyDraft key, String from) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(from, "from");
        return save(keys.resolve(key.id() + SUFFIX), from, root -> writeKey(root, key));
    }

    private static void writeCrate(ConfigurationNode root, CrateDraft crate) throws ConfigurateException {
        root.node("name").set(crate.name());
        root.node("key", "id").set(crate.keyId());
        root.node("key", "amount").set(crate.keyAmount());
        root.node("key", "kind").set("either");
        root.node("cost").setList(String.class, List.of());
        root.node("requirements").setList(String.class, List.of());
        root.node("shape", "type").set(crate.positions().isEmpty() ? "menu" : "block");
        root.node("shape", "material").set("CHEST");
        root.node("shape", "positions").setList(String.class, crate.positions());
        root.node("visibility", "mode").set("opener");
        root.node("animation").set("reel");
        root.node("cooldown").set(crate.cooldownSeconds());
        root.node("broadcast", "enabled").set(false);
        root.node("no-repeat").set(true);
        ConfigurationNode group = root.node("groups", GROUP);
        group.node("name").set("Loot");
        for (RewardDraft reward : crate.rewards()) {
            writeReward(group.node("rewards", reward.id()), reward);
        }
    }

    private static void writeReward(ConfigurationNode node, RewardDraft reward) throws ConfigurateException {
        node.node("weight").set(reward.weight());
        node.node("display", "name").set(reward.name());
        if (reward.icon().isPresent()) {
            node.node("display", "icon", "material").set(reward.icon().get());
        }
        if (!reward.items().isEmpty()) {
            node.node("items").setList(String.class, reward.items());
        }
        if (!reward.commands().isEmpty()) {
            node.node("commands").setList(String.class, reward.commands());
        }
        if (reward.playerLimit().isPresent()) {
            node.node("limits", "player", "amount").set(reward.playerLimit().get());
        }
    }

    private static void writeKey(ConfigurationNode root, KeyDraft key) throws ConfigurateException {
        root.node("name").set(key.name());
        root.node("item", "material").set(key.material());
        root.node("item", "amount").set(1);
        root.node("item", "glow").set(key.glow());
        if (!key.lore().isEmpty()) {
            root.node("item", "lore").setList(String.class, key.lore());
        }
    }

    private boolean save(Path file, String from, Written written) {
        if (Files.isRegularFile(file)) {
            return false;
        }
        HoconConfigurationLoader loader =
                HoconConfigurationLoader.builder().path(file).build();
        try {
            Files.createDirectories(Objects.requireNonNull(file.getParent(), "parent"));
            CommentedConfigurationNode root = loader.createNode();
            root.comment(header(from));
            written.into(root);
            loader.save(root);
            return true;
        } catch (IOException | RuntimeException unwritable) {
            problems.accept("the migrated file " + file + " could not be written: " + unwritable.getMessage());
            return false;
        }
    }

    private static String header(String from) {
        return "Migrated from " + from + ".\n"
                + "\n"
                + "This is an ordinary crate file. Read it, change it, and it behaves exactly as one you\n"
                + "wrote yourself. Its weights are the numbers that product used, and a weight here is a\n"
                + "share of its group rather than a percentage: see the shipped crates/common.conf for what\n"
                + "that means.\n"
                + "\n"
                + "What could not be carried across is listed under migrations/ in this plugin's folder,\n"
                + "one file per migration, by setting and by value.";
    }

    @FunctionalInterface
    private interface Written {

        void into(ConfigurationNode root) throws ConfigurateException;
    }
}
