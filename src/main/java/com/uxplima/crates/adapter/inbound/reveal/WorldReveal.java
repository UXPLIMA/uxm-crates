package com.uxplima.crates.adapter.inbound.reveal;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.uxmlib.hologram.Easing;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologram;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import org.jspecify.annotations.Nullable;

public final class WorldReveal {

    private static final double BASE_HEIGHT = 1.4;

    private final HologramPackets packets;
    private final Scheduler scheduler;
    private final Location anchor;
    private final Animation animation;
    private final List<Component> faces;
    private final Set<UUID> audience;
    private final Runnable onFinished;
    private final AtomicBoolean finished = new AtomicBoolean();
    private final Easing easing;

    private @Nullable PacketHologram hologram;
    private @Nullable TaskHandle frames;
    private int frame;

    private int heard;

    public WorldReveal(
            HologramPackets packets,
            Scheduler scheduler,
            Location block,
            Animation animation,
            List<Component> faces,
            Set<UUID> audience,
            Runnable onFinished) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.anchor = Objects.requireNonNull(block, "block").clone().add(0.5, BASE_HEIGHT, 0.5);
        this.animation = Objects.requireNonNull(animation, "animation");
        this.faces = List.copyOf(faces);
        this.audience = Set.copyOf(audience);
        this.onFinished = Objects.requireNonNull(onFinished, "onFinished");
        this.easing = RevealEasing.of(animation.easing());
    }

    public void start() {
        this.hologram = PacketHologram.show(
                packets,
                scheduler,
                anchor,
                HologramAppearance.defaults(),
                viewer -> List.of(faceFor(viewer)),
                viewDistance(),
                animation.framePeriod());
        Duration period = animation.framePeriod();
        this.frames = scheduler.regionTimer(anchor, period, period, handle -> tick());
    }

    public void finish() {
        if (!finished.compareAndSet(false, true)) {
            return;
        }
        TaskHandle running = frames;
        if (running != null) {
            running.cancel();
            frames = null;
        }
        PacketHologram drawn = hologram;
        if (drawn != null) {
            drawn.remove();
            hologram = null;
        }
        RevealSounds.play(Bukkit.getServer(), animation.revealSound(), audience, anchor);
        onFinished.run();
    }

    public boolean isFinished() {
        return finished.get();
    }

    private void tick() {
        frame++;
        PacketHologram drawn = hologram;
        if (drawn == null) {
            return;
        }
        if (frame >= faces.size()) {
            drawn.setAppearance(HologramAppearance.defaults());
            drawn.update();
            finish();
            return;
        }
        int face = faces.isEmpty() ? 0 : RevealMotion.face(easing, progress(), faces.size());
        if (face != heard) {
            heard = face;
            RevealSounds.play(Bukkit.getServer(), animation.tickSound(), audience, anchor);
        }
        IdleMotion at = RevealMotion.at(animation, progress());
        drawn.setAppearance(HologramAppearance.defaults().withTranslation(at.x(), at.y(), at.z()));
        drawn.update();
    }

    private Component faceFor(Player viewer) {
        if (!audience.contains(viewer.getUniqueId())) {
            return Component.empty();
        }
        if (faces.isEmpty()) {
            return Component.empty();
        }
        return faces.get(RevealMotion.face(easing, progress(), faces.size()));
    }

    private double progress() {
        return faces.size() <= 1 ? 1 : Math.min(1, frame / (double) (faces.size() - 1));
    }

    private static double viewDistance() {
        return PacketHologram.DEFAULT_VIEW_DISTANCE;
    }
}
