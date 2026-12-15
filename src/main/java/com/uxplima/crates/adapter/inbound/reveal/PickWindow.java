package com.uxplima.crates.adapter.inbound.reveal;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.domain.crate.Selection;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.gui.style.MenuTitles;
import com.uxplima.uxmlib.item.ItemBuilder;

public final class PickWindow implements InventoryHolder {

    private static final int ROW = 9;

    private static final Material COVER = Material.BLACK_STAINED_GLASS_PANE;

    private final Inventory inventory;
    private final Player viewer;
    private final List<Reward> faces;
    private final Selection selection;
    private final List<ItemStack> shown;
    private final ItemStack cover;
    private final WindowFrame frame;
    private final Set<Integer> taken = new LinkedHashSet<>();
    private final Consumer<List<Reward>> onPicked;
    private final Runnable onAbandoned;
    private final AtomicBoolean settled = new AtomicBoolean();

    public PickWindow(
            Player viewer,
            Component title,
            List<Reward> faces,
            Selection selection,
            RewardTiles tiles,
            WindowFrame frame,
            Consumer<List<Reward>> onPicked,
            Runnable onAbandoned) {
        this.viewer = Objects.requireNonNull(viewer, "viewer");
        this.faces = List.copyOf(Objects.requireNonNull(faces, "faces"));
        this.selection = Objects.requireNonNull(selection, "selection");
        this.onPicked = Objects.requireNonNull(onPicked, "onPicked");
        this.onAbandoned = Objects.requireNonNull(onAbandoned, "onAbandoned");
        this.frame = Objects.requireNonNull(frame, "frame");
        Objects.requireNonNull(tiles, "tiles");
        List<ItemStack> drawn = new ArrayList<>(this.faces.size());
        for (Reward reward : this.faces) {
            drawn.add(tiles.of(reward, viewer, Optional.of(Keys.MENU_PICK_ACTION)));
        }
        this.shown = List.copyOf(drawn);
        this.cover = ItemBuilder.of(COVER).amount(1).build();
        this.inventory = Bukkit.createInventory(
                this, rowsFor(this.faces.size()), MenuTitles.centre(Objects.requireNonNull(title)));
    }

    static int rowsFor(int faces) {
        int rows = Math.max(1, Math.min(6, (faces + ROW - 1) / ROW));
        return rows * ROW;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public Player viewer() {
        return viewer;
    }

    public void open() {
        draw();
        viewer.openInventory(inventory);
    }

    public void take(int slot) {
        if (settled.get() || slot < 0 || slot >= faces.size() || taken.contains(slot)) {
            return;
        }
        if (!selection.wants(taken.size(), faces.size())) {
            return;
        }
        taken.add(slot);
        draw();
        if (!selection.wants(taken.size(), faces.size())) {
            settle();
        }
    }

    public void closed() {
        if (settled.get()) {
            return;
        }
        if (taken.isEmpty()) {
            if (settled.compareAndSet(false, true)) {
                onAbandoned.run();
            }
            return;
        }
        settle();
    }

    public boolean isSettled() {
        return settled.get();
    }

    private void settle() {
        if (!settled.compareAndSet(false, true)) {
            return;
        }
        List<Reward> chosen = new ArrayList<>(taken.size());
        for (int slot : taken) {
            chosen.add(faces.get(slot));
        }
        onPicked.accept(List.copyOf(chosen));
    }

    private void draw() {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (slot >= faces.size()) {
                inventory.setItem(slot, frame.fill());
                continue;
            }
            boolean visible = !selection.faceDown() || taken.contains(slot);
            inventory.setItem(slot, visible ? shown.get(slot) : cover);
        }
    }
}
