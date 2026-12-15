package com.uxplima.crates.adapter.inbound.gui;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;

record DrawnProperty(EditableProperty inner, BiFunction<Player, String, Component> draw) implements EditableProperty {

    DrawnProperty {
        Objects.requireNonNull(inner, "inner");
        Objects.requireNonNull(draw, "draw");
    }

    @Override
    public String label() {
        return inner.label();
    }

    @Override
    public String valueLore(Player viewer) {
        return inner.valueLore(viewer);
    }

    @Override
    public Optional<Component> drawnValue(Player viewer) {
        return Optional.of(draw.apply(viewer, inner.valueLore(viewer)));
    }

    @Override
    public String action() {
        return inner.action();
    }

    @Override
    public Material icon() {
        return inner.icon();
    }

    @Override
    public void onClick(PropertyClick click) {
        inner.onClick(click);
    }
}
