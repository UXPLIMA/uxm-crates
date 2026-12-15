package com.uxplima.crates.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.ItemConfig;
import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.text.style.Styler;

public final class KeyItems {

    private static final String KEY_MARK = "crate-key";

    private final NamespacedKey mark;
    private final Styler styler;

    public KeyItems(Plugin plugin, Styler styler) {
        this.mark = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), KEY_MARK);
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    public ItemStack build(ItemSpec spec, Locale locale) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(locale, "locale");
        Optional<ItemStack> written = fromWritten(spec);
        if (written.isPresent()) {
            return written.get();
        }
        Material material =
                Optional.ofNullable(Material.matchMaterial(spec.material())).orElse(Material.STONE);
        ItemBuilder builder = ItemBuilder.of(material).amount(spec.amount()).glow(spec.glow());
        spec.name().ifPresent(name -> builder.name(Texts.of(styler, name, locale)));
        if (!spec.lore().isEmpty()) {
            builder.lore(Texts.of(styler, spec.lore(), locale));
        }
        spec.customModelData().ifPresent(builder::customModelData);
        spec.itemModel().map(NamespacedKey::fromString).ifPresent(builder::itemModel);
        return builder.build();
    }

    private Optional<ItemStack> fromWritten(ItemSpec spec) {
        if (spec.written().isEmpty()) {
            return Optional.empty();
        }
        try {
            return ItemSpecs.node(spec.written().get())
                    .map(node -> ItemConfig.load(node).amount(spec.amount()).build());
        } catch (RuntimeException refused) {
            return Optional.empty();
        }
    }

    public ItemStack build(KeyDefinition key, int amount, Locale locale) {
        Objects.requireNonNull(key, "key");
        ItemSpec spec = key.item();
        ItemStack stack = build(
                new ItemSpec(
                        spec.material(),
                        Math.max(1, Math.min(64, amount)),
                        spec.name().isPresent() ? spec.name() : Optional.of(key.name()),
                        spec.lore(),
                        spec.glow(),
                        spec.customModelData(),
                        spec.itemModel(),
                        spec.written()),
                locale);
        stack.editMeta(meta -> Pdc.set(
                meta.getPersistentDataContainer(),
                mark,
                PersistentDataType.STRING,
                key.id().value()));
        return stack;
    }

    public Optional<KeyId> keyOf(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return Optional.empty();
        }
        return Pdc.get(stack.getPersistentDataContainer(), mark, PersistentDataType.STRING)
                .map(KeyId::new);
    }
}
