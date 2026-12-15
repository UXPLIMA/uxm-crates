package com.uxplima.crates.adapter.inbound.reveal;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.port.AnimationCatalog;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologram;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;

public final class CrateIdleEffects {

    private static final double HEIGHT = 0.9;

    private static final float SCALE = 0.8f;

    private final CrateCatalog crates;
    private final AnimationCatalog animations;
    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Styler styler;
    private final PluginSettings settings;
    private final PacketLayer packets;
    private final Consumer<String> problems;

    private final List<Effect> drawn = new ArrayList<>();

    public CrateIdleEffects(
            CrateCatalog crates,
            AnimationCatalog animations,
            Server server,
            Scheduler scheduler,
            Messages messages,
            Styler styler,
            PluginSettings settings,
            PacketLayer packets,
            Consumer<String> problems) {
        this.crates = Objects.requireNonNull(crates, "crates");
        this.animations = Objects.requireNonNull(animations, "animations");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public void draw() {
        removeAll();
        Optional<HologramPackets> writer = packets.packets();
        if (writer.isEmpty()) {
            return;
        }
        for (Crate crate : crates.all()) {
            crate.decoration().idleEffect().ifPresent(id -> start(crate, id, writer.get()));
        }
    }

    public void removeAll() {
        for (Effect effect : drawn) {
            effect.stop();
        }
        drawn.clear();
    }

    private void start(Crate crate, String animationId, HologramPackets writer) {
        Optional<Animation> found = animations.find(animationId);
        if (found.isEmpty()) {
            problems.accept("the crate " + crate.id() + " names the idle effect " + animationId
                    + ", and no file under animations/ carries that name, so nothing is drawn around it");
            return;
        }
        Animation animation = found.get();
        List<Localised> faces = facesOf(crate, animation);
        if (faces.isEmpty()) {
            return;
        }
        PluginSettings.Idle idle = settings.current().idle();
        for (WorldPosition position : crate.positions()) {
            anchorOf(position).ifPresent(anchor -> drawn.add(open(anchor, animation, faces, idle, writer)));
        }
    }

    private Effect open(
            Location anchor,
            Animation animation,
            List<Localised> faces,
            PluginSettings.Idle idle,
            HologramPackets writer) {
        Effect effect = new Effect(animation, faces, messages, styler);
        PacketHologram hologram = PacketHologram.show(
                writer,
                scheduler,
                anchor,
                appearance(),
                effect::faceFor,
                idle.viewDistance(),
                Duration.ofMillis(idle.lookForViewersMillis()));
        Duration period = animation.framePeriod();
        effect.run(hologram, scheduler.regionTimer(anchor, period, period, handle -> effect.tick()));
        return effect;
    }

    private static HologramAppearance appearance() {
        return HologramAppearance.defaults().withScale(SCALE);
    }

    private static List<Localised> facesOf(Crate crate, Animation animation) {
        List<Localised> faces = new ArrayList<>();
        for (String decoy : animation.decoyMaterials()) {
            faces.add(Localised.of(decoy));
        }
        if (!faces.isEmpty()) {
            return List.copyOf(faces);
        }
        for (Reward reward : crate.rewards().rewards()) {
            faces.add(reward.display().name());
        }
        return List.copyOf(faces);
    }

    private Optional<Location> anchorOf(WorldPosition position) {
        World world = server.getWorld(position.world());
        return world == null
                ? Optional.empty()
                : Optional.of(new Location(world, position.x() + 0.5, position.y() + HEIGHT, position.z() + 0.5));
    }

    private static final class Effect {

        private final Animation animation;
        private final List<Localised> faces;
        private final Messages messages;
        private final Styler styler;

        private @Nullable PacketHologram hologram;
        private @Nullable TaskHandle frames;
        private int frame;

        Effect(Animation animation, List<Localised> faces, Messages messages, Styler styler) {
            this.animation = animation;
            this.faces = List.copyOf(faces);
            this.messages = messages;
            this.styler = styler;
        }

        void run(PacketHologram drawn, TaskHandle loop) {
            this.hologram = drawn;
            this.frames = loop;
        }

        void tick() {
            PacketHologram drawn = hologram;
            if (drawn == null || drawn.viewerCount() == 0) {
                return;
            }
            frame++;
            IdleMotion at = IdleMotion.of(animation, frame, animation.frameCount());
            drawn.setAppearance(appearance().withTranslation(at.x(), at.y(), at.z()));
            drawn.update();
        }

        List<Component> faceFor(Player viewer) {
            Locale locale = messages.localeOf(viewer);
            Localised face = faces.get(Math.floorMod(frame, faces.size()));
            return List.of(Texts.of(styler, face, locale));
        }

        void stop() {
            TaskHandle running = frames;
            if (running != null) {
                running.cancel();
                frames = null;
            }
            PacketHologram shown = hologram;
            if (shown != null) {
                shown.remove();
                hologram = null;
            }
        }
    }
}
