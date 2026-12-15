package com.uxplima.crates.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.crates.application.port.LandAccess;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimWorld;

public final class SeamLandAccess implements LandAccess {

    private final ClaimProvider claims;
    private final Server server;
    private final PluginSettings settings;

    public SeamLandAccess(ClaimProvider claims, Server server, PluginSettings settings) {
        this.claims = Objects.requireNonNull(claims, "claims");
        this.server = Objects.requireNonNull(server, "server");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public boolean active() {
        return claims.active();
    }

    @Override
    public boolean mayPlace(UUID player, WorldPosition position) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(position, "position");
        return settings.current().claims().placeInsideOthersClaims() || owns(player, position);
    }

    @Override
    public boolean mayOpen(UUID player, WorldPosition position) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(position, "position");
        return settings.current().claims().openInsideOthersClaims() || owns(player, position);
    }

    private boolean owns(UUID player, WorldPosition position) {
        if (!claims.active()) {
            return true;
        }
        World world = server.getWorld(position.world());
        if (world == null) {
            return true;
        }
        Optional<ClaimProvider.ClaimLookup> claim = claims.claimAt(ClaimWorld.of(world), position.x(), position.z());
        return claim.isEmpty() || claim.get().isTrusted(player);
    }
}
