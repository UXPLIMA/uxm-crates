package com.uxplima.crates.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import com.uxplima.uxmlib.item.ItemWriter;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class CapturedItems {

    private CapturedItems() {}

    public static ItemSpec of(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        ItemMeta meta = stack.hasItemMeta() ? stack.getItemMeta() : null;
        return new ItemSpec(
                stack.getType().name(),
                Math.max(1, Math.min(64, stack.getAmount())),
                meta == null ? Optional.empty() : nameOf(meta),
                meta == null ? List.of() : loreOf(meta),
                meta != null && (meta.hasEnchants() || meta.hasEnchantmentGlintOverride()),
                modelDataOf(meta),
                itemModelOf(meta),
                block(stack));
    }

    private static Optional<String> block(ItemStack stack) {
        if (ItemWriter.isPlain(stack)) {
            return Optional.empty();
        }
        try {
            java.io.StringWriter out = new java.io.StringWriter();
            HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                    .sink(() -> new java.io.BufferedWriter(out))
                    .build();
            ConfigurationNode node = loader.createNode();
            ItemWriter.write(stack, node);
            loader.save(node);
            return Optional.of(out.toString());
        } catch (ConfigurateException | RuntimeException unwritable) {
            return Optional.empty();
        }
    }

    private static Optional<Localised> nameOf(ItemMeta meta) {
        Component name = meta.displayName();
        return name == null ? Optional.empty() : Optional.of(Localised.of(written(name)));
    }

    private static List<Localised> loreOf(ItemMeta meta) {
        List<Component> lines = meta.lore();
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        List<Localised> lore = new ArrayList<>(lines.size());
        for (Component line : lines) {
            lore.add(Localised.of(written(line)));
        }
        return List.copyOf(lore);
    }

    private static Optional<Integer> modelDataOf(@org.jspecify.annotations.Nullable ItemMeta meta) {
        if (meta == null || !meta.hasCustomModelDataComponent()) {
            return Optional.empty();
        }
        List<Float> floats = meta.getCustomModelDataComponent().getFloats();
        if (floats.size() != 1) {
            return Optional.empty();
        }
        float only = floats.get(0);
        return only == Math.rint(only) ? Optional.of((int) only) : Optional.empty();
    }

    private static Optional<String> itemModelOf(@org.jspecify.annotations.Nullable ItemMeta meta) {
        if (meta == null || !meta.hasItemModel()) {
            return Optional.empty();
        }
        NamespacedKey model = meta.getItemModel();
        return model == null ? Optional.empty() : Optional.of(model.asString());
    }

    private static String written(Component text) {
        return MiniMessage.miniMessage().serialize(text);
    }
}
