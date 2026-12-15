package com.uxplima.crates.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import com.uxplima.crates.adapter.inbound.CrateAdministration;
import com.uxplima.crates.adapter.outbound.LinkTools;
import com.uxplima.crates.domain.CrateId;

public final class LinkToolListener implements Listener {

    private static final String PLACE = "uxmcrates.admin.place";

    private static final String REMOVE = "uxmcrates.admin.remove";

    private final LinkTools tools;
    private final CrateAdministration administration;

    public LinkToolListener(LinkTools tools, CrateAdministration administration) {
        this.tools = Objects.requireNonNull(tools, "tools");
        this.administration = Objects.requireNonNull(administration, "administration");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        tools.crateOf(event.getItem()).ifPresent(crate -> use(event, crate, block));
    }

    private void use(PlayerInteractEvent event, CrateId crate, Block block) {
        Player operator = event.getPlayer();
        Action action = event.getAction();
        if (action == Action.RIGHT_CLICK_BLOCK && operator.hasPermission(PLACE)) {
            event.setCancelled(true);
            administration.placeAt(operator, crate.value(), block);
        } else if (action == Action.LEFT_CLICK_BLOCK && operator.hasPermission(REMOVE)) {
            event.setCancelled(true);
            administration.removeAt(operator, block);
        }
    }
}
