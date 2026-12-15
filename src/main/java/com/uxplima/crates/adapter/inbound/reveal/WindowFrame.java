package com.uxplima.crates.adapter.inbound.reveal;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.Nullable;

public final class WindowFrame {

    private final @Nullable ItemStack fill;

    private WindowFrame(@Nullable ItemStack fill) {
        this.fill = fill;
    }

    public static WindowFrame of(String fill) {
        Objects.requireNonNull(fill, "fill");
        return new WindowFrame(pane(fill));
    }

    void paint(Inventory window) {
        for (int slot = 0; slot < window.getSize(); slot++) {
            window.setItem(slot, fill == null ? null : fill.clone());
        }
    }

    @Nullable ItemStack fill() {
        return fill == null ? null : fill.clone();
    }

    static @Nullable ItemStack pane(String name) {
        if (name.isBlank()) {
            return null;
        }
        Material material = Material.matchMaterial(name.trim().toUpperCase(Locale.ROOT));
        if (material == null || material.isAir() || !material.isItem()) {
            return null;
        }
        return ItemBuilder.of(material).amount(1).hideTooltip(true).build();
    }
}
