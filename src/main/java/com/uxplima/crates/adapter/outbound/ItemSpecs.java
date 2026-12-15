package com.uxplima.crates.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class ItemSpecs {

    private static final String MATERIAL = "material";
    private static final String AMOUNT = "amount";
    private static final String NAME = "name";
    private static final String LORE = "lore";
    private static final String GLOW = "glow";
    private static final String MODEL_DATA = "model-data";
    private static final String ITEM_MODEL = "item-model";

    private static final java.util.Set<String> SUMMARISED =
            java.util.Set.of(MATERIAL, AMOUNT, NAME, LORE, GLOW, MODEL_DATA, ITEM_MODEL);

    private ItemSpecs() {}

    static List<ItemSpec> readList(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        return node.childrenList().stream()
                .map(ItemSpecs::read)
                .flatMap(Optional::stream)
                .toList();
    }

    static Optional<ItemSpec> read(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        if (node.virtual()) {
            return Optional.empty();
        }
        if (!node.isMap()) {
            return shorthand(node.getString(""));
        }
        String material = node.node(MATERIAL).getString("");
        if (material.isBlank()) {
            return Optional.empty();
        }
        Localised name = ContentText.read(node.node(NAME), "");
        return Optional.of(new ItemSpec(
                material,
                clampAmount(node.node(AMOUNT).getInt(1)),
                name.plain().isEmpty() ? Optional.empty() : Optional.of(name),
                ContentText.readLines(node.node(LORE)),
                node.node(GLOW).getBoolean(false),
                optionalInt(node.node(MODEL_DATA)),
                optionalString(node.node(ITEM_MODEL)),
                written(node)));
    }

    private static Optional<String> written(ConfigurationNode node) {
        boolean beyond =
                node.childrenMap().keySet().stream().map(String::valueOf).anyMatch(key -> !SUMMARISED.contains(key));
        if (!beyond) {
            return Optional.empty();
        }
        try {
            java.io.StringWriter out = new java.io.StringWriter();
            HoconConfigurationLoader.builder()
                    .sink(() -> new java.io.BufferedWriter(out))
                    .build()
                    .save(node);
            return Optional.of(out.toString());
        } catch (ConfigurateException unwritable) {
            return Optional.empty();
        }
    }

    public static Optional<String> write(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        if (node.virtual() || node.empty()) {
            return Optional.empty();
        }
        try {
            java.io.StringWriter out = new java.io.StringWriter();
            HoconConfigurationLoader.builder()
                    .sink(() -> new java.io.BufferedWriter(out))
                    .build()
                    .save(node);
            return Optional.of(out.toString());
        } catch (ConfigurateException unwritable) {
            return Optional.empty();
        }
    }

    public static Optional<ConfigurationNode> node(String written) {
        Objects.requireNonNull(written, "written");
        try {
            return Optional.of(HoconConfigurationLoader.builder()
                    .source(() -> new java.io.BufferedReader(new java.io.StringReader(written)))
                    .build()
                    .load());
        } catch (ConfigurateException unreadable) {
            return Optional.empty();
        }
    }

    private static Optional<ItemSpec> shorthand(String written) {
        String trimmed = written == null ? "" : written.trim();
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }
        int space = trimmed.indexOf(' ');
        if (space < 0) {
            return Optional.of(ItemSpec.of(trimmed, 1));
        }
        String material = trimmed.substring(0, space).trim();
        String count = trimmed.substring(space + 1).trim();
        try {
            return Optional.of(ItemSpec.of(material, clampAmount(Integer.parseInt(count))));
        } catch (NumberFormatException notANumber) {
            return Optional.of(ItemSpec.of(material, 1));
        }
    }

    private static int clampAmount(int written) {
        return Math.max(1, Math.min(64, written));
    }

    private static Optional<Integer> optionalInt(ConfigurationNode node) {
        return node.virtual() ? Optional.empty() : Optional.of(node.getInt(0));
    }

    private static Optional<String> optionalString(ConfigurationNode node) {
        String value = node.getString("");
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
    }
}
