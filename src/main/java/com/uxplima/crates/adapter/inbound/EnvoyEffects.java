package com.uxplima.crates.adapter.inbound;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.outbound.Effects;
import com.uxplima.crates.domain.envoy.Envoy;

public final class EnvoyEffects {

    private final Effects effects;

    public EnvoyEffects(Effects effects) {
        this.effects = Objects.requireNonNull(effects, "effects");
    }

    public void onStart(Envoy envoy) {
        effects.runForAll(envoy.onStart());
    }

    public void onCollect(Player player, Envoy envoy) {
        effects.run(player, envoy.onCollect());
    }

    public void onEnd(Envoy envoy) {
        effects.runForAll(envoy.onEnd());
    }
}
