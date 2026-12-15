package com.uxplima.crates.adapter.outbound;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class CrateWriter {

    public static final String TEMPLATE = "editor/new-crate.conf";

    private static final String SUFFIX = ".conf";
    private static final String REWARDS = "rewards";
    private static final String GROUPS = "groups";

    private static final int DEFAULT_WEIGHT = 10;

    private final Path folder;
    private final ClassLoader resources;
    private final Consumer<String> problems;

    public CrateWriter(Path folder, ClassLoader resources, Consumer<String> problems) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.resources = Objects.requireNonNull(resources, "resources");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public boolean exists(CrateId id) {
        Objects.requireNonNull(id, "id");
        return Files.isRegularFile(fileOf(id));
    }

    public boolean create(CrateId id) {
        Objects.requireNonNull(id, "id");
        Path file = fileOf(id);
        if (Files.isRegularFile(file)) {
            return false;
        }
        try (InputStream template = resources.getResourceAsStream(TEMPLATE)) {
            if (template == null) {
                problems.accept("the crate template " + TEMPLATE + " is missing from the jar");
                return false;
            }
            Files.createDirectories(folder);
            Files.copy(template, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException unwritable) {
            problems.accept("the crate file " + file + " could not be created: " + unwritable.getMessage());
            return false;
        }
    }

    public boolean write(CrateId id, Map<String, Object> values) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(values, "values");
        return edit(id, root -> {
            for (Map.Entry<String, Object> entry : values.entrySet()) {
                ConfigurationNode node = root.node((Object[]) entry.getKey().split("\\.", -1));
                Object value = entry.getValue();
                node.raw(value instanceof String written && written.isBlank() ? null : value);
            }
        });
    }

    public boolean writeRewards(CrateId id, String group, List<ItemSpec> captured) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(captured, "captured");
        if (captured.isEmpty()) {
            return false;
        }
        return edit(id, root -> {
            ConfigurationNode rewards = root.node(GROUPS, group, REWARDS);
            rewards.raw(null);
            Set<String> taken = new LinkedHashSet<>();
            for (ItemSpec item : captured) {
                writeReward(rewards.node(idFor(item, taken)), item);
            }
        });
    }

    public Optional<String> addReward(CrateId id, String group, ItemSpec item) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(item, "item");
        List<String> chosen = new ArrayList<>(1);
        boolean written = edit(id, root -> {
            ConfigurationNode rewards = root.node(GROUPS, group, REWARDS);
            Set<String> taken = new LinkedHashSet<>();
            for (Object key : rewards.childrenMap().keySet()) {
                taken.add(String.valueOf(key));
            }
            String reward = idFor(item, taken);
            writeReward(rewards.node(reward), item);
            chosen.add(reward);
        });
        return written && !chosen.isEmpty() ? Optional.of(chosen.get(0)) : Optional.empty();
    }

    public boolean removeReward(CrateId id, String group, String reward) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(reward, "reward");
        return edit(id, root -> root.node(GROUPS, group, REWARDS, reward).raw(null));
    }

    public boolean writeRewardItem(CrateId id, String group, String reward, ItemSpec item) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(item, "item");
        return edit(id, root -> {
            ConfigurationNode items = root.node(GROUPS, group, REWARDS, reward, "items");
            items.raw(null);
            writeItem(items.appendListNode(), item);
        });
    }

    public boolean delete(CrateId id) {
        Objects.requireNonNull(id, "id");
        try {
            return Files.deleteIfExists(fileOf(id));
        } catch (IOException undeletable) {
            problems.accept("the crate file of " + id + " could not be deleted: " + undeletable.getMessage());
            return false;
        }
    }

    private static void writeReward(ConfigurationNode reward, ItemSpec item) throws ConfigurateException {
        reward.node("weight").set(DEFAULT_WEIGHT);
        if (item.name().isPresent()) {
            reward.node("display", "name").set(item.name().get().plain());
        }
        ConfigurationNode items = reward.node("items");
        items.raw(null);
        writeItem(items.appendListNode(), item);
    }

    private static void writeItem(ConfigurationNode node, ItemSpec item) throws ConfigurateException {
        if (item.written().isPresent()) {
            Optional<ConfigurationNode> block = ItemSpecs.node(item.written().get());
            if (block.isPresent()) {
                node.set(block.get().raw());
                node.node("amount").set(item.amount());
                return;
            }
        }
        if (isPlain(item)) {
            node.set(item.material() + " " + item.amount());
            return;
        }
        node.node("material").set(item.material());
        node.node("amount").set(item.amount());
        if (item.name().isPresent()) {
            node.node("name").set(item.name().get().plain());
        }
        if (!item.lore().isEmpty()) {
            List<String> lines = new ArrayList<>();
            for (Localised line : item.lore()) {
                lines.add(line.plain());
            }
            node.node("lore").setList(String.class, lines);
        }
        if (item.glow()) {
            node.node("glow").set(true);
        }
        if (item.customModelData().isPresent()) {
            node.node("model-data").set(item.customModelData().get());
        }
        if (item.itemModel().isPresent()) {
            node.node("item-model").set(item.itemModel().get());
        }
    }

    private static boolean isPlain(ItemSpec item) {
        return item.written().isEmpty()
                && item.name().isEmpty()
                && item.lore().isEmpty()
                && !item.glow()
                && item.customModelData().isEmpty()
                && item.itemModel().isEmpty();
    }

    static String idFor(ItemSpec item, Set<String> taken) {
        String base = item.material().toLowerCase(Locale.ROOT).replace('_', '-');
        String id = base;
        int suffix = 2;
        while (!taken.add(id)) {
            id = base + "-" + suffix;
            suffix++;
        }
        return id;
    }

    private boolean edit(CrateId id, Change change) {
        Path file = fileOf(id);
        HoconConfigurationLoader loader =
                HoconConfigurationLoader.builder().path(file).build();
        try {
            ConfigurationNode root = loader.load();
            change.apply(root);
            loader.save(root);
            return true;
        } catch (ConfigurateException | IllegalStateException unwritable) {
            problems.accept("the crate file " + file + " could not be written: " + unwritable.getMessage());
            return false;
        }
    }

    private Path fileOf(CrateId id) {
        return folder.resolve(id.value() + SUFFIX);
    }

    @FunctionalInterface
    private interface Change {

        void apply(ConfigurationNode root) throws ConfigurateException;
    }
}
