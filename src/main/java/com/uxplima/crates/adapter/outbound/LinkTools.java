package com.uxplima.crates.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.style.Styler;

public final class LinkTools {

    private static final String TOOL_MARK = "link-tool";

    private static final String CRATE = "crate";

    private final NamespacedKey mark;
    private final Styler styler;

    public LinkTools(Plugin plugin, Styler styler) {
        this.mark = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), TOOL_MARK);
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    public ItemStack build(ItemSpec spec, Crate crate, Locale locale) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(locale, "locale");
        Component name = Texts.of(styler, crate.name(), locale);
        Material material =
                Optional.ofNullable(Material.matchMaterial(spec.material())).orElse(Material.BLAZE_ROD);
        ItemBuilder builder = ItemBuilder.of(material).amount(1).glow(spec.glow());
        spec.name().ifPresent(written -> builder.name(interpolated(written, name, locale)));
        if (!spec.lore().isEmpty()) {
            List<Component> lore = new ArrayList<>(spec.lore().size());
            for (Localised line : Texts.inOneLanguage(spec.lore(), locale)) {
                lore.add(interpolated(line, name, locale));
            }
            builder.lore(lore);
        }
        spec.customModelData().ifPresent(builder::customModelData);
        spec.itemModel().map(NamespacedKey::fromString).ifPresent(builder::itemModel);
        ItemStack stack = builder.build();
        stack.editMeta(meta -> Pdc.set(
                meta.getPersistentDataContainer(),
                mark,
                PersistentDataType.STRING,
                crate.id().value()));
        return stack;
    }

    public Optional<CrateId> crateOf(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return Optional.empty();
        }
        return Pdc.get(stack.getPersistentDataContainer(), mark, PersistentDataType.STRING)
                .map(CrateId::new);
    }

    private Component interpolated(Localised written, Component crateName, Locale locale) {
        return Text.mini(Texts.styled(styler, written.in(locale), locale), Text.component(CRATE, crateName));
    }
}
