package com.uxplima.crates.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import com.uxplima.crates.adapter.inbound.CrateFlow;
import com.uxplima.crates.adapter.inbound.gui.PreviewWindow;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.WorldPosition;

public final class CrateBlockListener implements Listener {

    private final CrateCatalog crates;
    private final CrateFlow flow;
    private final PreviewWindow preview;

    public CrateBlockListener(CrateCatalog crates, CrateFlow flow, PreviewWindow preview) {
        this.crates = Objects.requireNonNull(crates, "crates");
        this.flow = Objects.requireNonNull(flow, "flow");
        this.preview = Objects.requireNonNull(preview, "preview");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || event.getAction() == Action.PHYSICAL) {
            return;
        }
        Optional<Crate> crate = crates.at(CrateFlow.positionOf(block.getLocation()));
        if (crate.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        WorldPosition position = CrateFlow.positionOf(block.getLocation());
        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            preview.open(player, crate.get().id());
            return;
        }
        flow.open(
                player,
                OpenCrate.Request.atBlock(player.getUniqueId(), crate.get().id(), position),
                Optional.of(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (isCrate(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isCrate);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isCrate);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isCrate)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isCrate)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (isCrate(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (isCrate(event.getToBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityChange(EntityChangeBlockEvent event) {
        if (isCrate(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    private boolean isCrate(Block block) {
        return crates.at(CrateFlow.positionOf(block.getLocation())).isPresent();
    }
}
