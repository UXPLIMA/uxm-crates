package com.uxplima.crates.adapter.inbound.gui;

import java.util.Locale;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.providers.IconProvider;
import com.uxplima.uxmlib.menu.providers.IconProviderRegistry;
import com.uxplima.uxmlib.menu.providers.IconProviders;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class GapIcon implements IconProvider {

    private static final String PREFIX = "crates:gap:";

    private GapIcon() {}

    public static IconProviders chain() {
        IconProviderRegistry registry = new IconProviderRegistry();
        registry.register(new GapIcon());
        return IconProviders.defaults().withRuntime(registry);
    }

    static String of(String material) {
        Material named = Material.matchMaterial(material.strip());
        return named != null && named.isAir() ? material : PREFIX + material;
    }

    @Override
    public Optional<ItemStack> icon(String spec, MenuContext ctx) {
        String written = spec.strip();
        if (!written.toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
            return Optional.empty();
        }
        Material material = Material.matchMaterial(written.substring(PREFIX.length()));
        if (material == null || !material.isItem()) {
            return Optional.empty();
        }
        return Optional.of(ItemBuilder.of(material).hideTooltip(true).build());
    }
}
