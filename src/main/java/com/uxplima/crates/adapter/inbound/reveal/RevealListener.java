package com.uxplima.crates.adapter.inbound.reveal;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

public final class RevealListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof WindowReveal reveal)) {
            return;
        }
        event.setCancelled(true);
        boolean shift = event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT;
        if (shift && reveal.skippable()) {
            reveal.finish();
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onPick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof PickWindow picker)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == event.getInventory()) {
            picker.take(event.getSlot());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof WindowReveal || holder instanceof PickWindow) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof WindowReveal reveal) {
            reveal.finish();
        } else if (holder instanceof PickWindow picker) {
            picker.closed();
        }
    }
}
