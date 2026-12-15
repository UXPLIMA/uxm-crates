package com.uxplima.crates.adapter.inbound.reveal;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.inbound.EnvoyRuns;
import com.uxplima.crates.adapter.inbound.TimeText;
import com.uxplima.crates.adapter.outbound.ItemSpecs;
import com.uxplima.crates.adapter.outbound.PlayerTotals;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.HologramStyle;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.envoy.Envoy;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import com.uxplima.uxmlib.packet.display.HologramAppearanceConfig;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologram;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class CrateHolograms implements EnvoyRuns.Marks {

    private static final String KEYS = "%keys%";

    private static final String COOLDOWN = "%cooldown%";

    private static final String LEFT = "%left%";

    private static final String KEYS_TAG = "uxmcrates_keys";

    private static final String COOLDOWN_TAG = "uxmcrates_cooldown";

    private static final String LEFT_TAG = "uxmcrates_left";

    private final CrateCatalog crates;
    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Styler styler;
    private final PlayerTotals totals;
    private final PacketLayer packets;

    private final java.time.Clock clock;

    private final java.util.function.Consumer<String> problems;

    private final List<PacketHologram> drawn = new ArrayList<>();

    private final Map<WorldPosition, PacketHologram> drops = new ConcurrentHashMap<>();

    public CrateHolograms(
            CrateCatalog crates,
            Server server,
            Scheduler scheduler,
            Messages messages,
            Styler styler,
            PlayerTotals totals,
            PacketLayer packets,
            java.time.Clock clock,
            java.util.function.Consumer<String> problems) {
        this.crates = Objects.requireNonNull(crates, "crates");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.totals = Objects.requireNonNull(totals, "totals");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public void draw() {
        removePlaced();
        Optional<HologramPackets> writer = packets.packets();
        if (writer.isEmpty()) {
            return;
        }
        for (Crate crate : crates.all()) {
            if (crate.decoration().hologramLines().isEmpty()) {
                continue;
            }
            HologramStyle style = crate.decoration().hologram();
            HologramAppearance look = appearanceOf(crate);
            for (WorldPosition position : crate.positions()) {
                anchorOf(position, style)
                        .ifPresent(anchor -> drawn.add(PacketHologram.show(
                                writer.get(),
                                scheduler,
                                anchor,
                                look,
                                viewer -> linesFor(crate, crate.decoration().hologramLines(), viewer, Instant.MAX),
                                style.viewDistance(),
                                Duration.ofMillis(style.refreshMillis()))));
            }
        }
    }

    @Override
    public void landed(Envoy envoy, WorldPosition at, Instant endsAt) {
        Optional<HologramPackets> writer = packets.packets();
        Optional<Crate> found = crates.find(envoy.crate());
        if (writer.isEmpty() || found.isEmpty()) {
            return;
        }
        Crate crate = found.get();
        List<Localised> written =
                envoy.hologram().isEmpty() ? crate.decoration().hologramLines() : envoy.hologram();
        if (written.isEmpty()) {
            return;
        }
        HologramStyle style = crate.decoration().hologram();
        HologramAppearance look = appearanceOf(crate);
        anchorOf(at, style).ifPresent(anchor -> {
            PacketHologram shown = PacketHologram.show(
                    writer.get(),
                    scheduler,
                    anchor,
                    look,
                    viewer -> linesFor(crate, written, viewer, endsAt),
                    style.viewDistance(),
                    Duration.ofMillis(style.refreshMillis()));
            PacketHologram before = drops.put(at, shown);
            if (before != null) {
                before.remove();
            }
        });
    }

    @Override
    public void gone(WorldPosition at) {
        PacketHologram shown = drops.remove(at);
        if (shown != null) {
            shown.remove();
        }
    }

    public void removeAll() {
        removePlaced();
        for (PacketHologram shown : drops.values()) {
            shown.remove();
        }
        drops.clear();
    }

    private void removePlaced() {
        for (PacketHologram hologram : drawn) {
            hologram.remove();
        }
        drawn.clear();
    }

    private List<Component> linesFor(Crate crate, List<Localised> written, Player viewer, Instant endsAt) {
        Locale locale = messages.localeOf(viewer);
        PlayerTotals.Snapshot snapshot = totals.of(viewer.getUniqueId());
        String keys = String.valueOf(snapshot.keys().getOrDefault(crate.key().key(), 0));
        Instant now = clock.instant();
        Component cooldown = snapshot.waitOn(crate.id(), now)
                .map(left -> TimeText.of(messages, viewer, left))
                .orElseGet(Component::empty);
        Component remaining = endsAt.equals(Instant.MAX) || !now.isBefore(endsAt)
                ? Component.empty()
                : TimeText.of(messages, viewer, Duration.between(now, endsAt));
        List<Component> lines = new ArrayList<>();
        for (Localised line : written) {
            String text = Texts.styled(styler, line.in(locale), locale)
                    .replace(KEYS, "<" + KEYS_TAG + ">")
                    .replace(COOLDOWN, "<" + COOLDOWN_TAG + ">")
                    .replace(LEFT, "<" + LEFT_TAG + ">");
            lines.add(Text.mini(
                    text,
                    Text.placeholder(KEYS_TAG, keys),
                    Text.component(COOLDOWN_TAG, cooldown),
                    Text.component(LEFT_TAG, remaining)));
        }
        return lines.isEmpty() ? List.of(Texts.of(styler, crate.name(), locale)) : lines;
    }

    private HologramAppearance appearanceOf(Crate crate) {
        Optional<String> written = crate.decoration().hologram().appearance();
        if (written.isEmpty()) {
            return HologramAppearance.defaults();
        }
        try {
            return ItemSpecs.node(written.get())
                    .map(HologramAppearanceConfig::load)
                    .orElseGet(HologramAppearance::defaults);
        } catch (RuntimeException refused) {
            problems.accept("the hologram of " + crate.id().value() + " could not be styled: " + refused.getMessage());
            return HologramAppearance.defaults();
        }
    }

    private Optional<Location> anchorOf(WorldPosition position, HologramStyle style) {
        World world = server.getWorld(position.world());
        return world == null
                ? Optional.empty()
                : Optional.of(
                        new Location(world, position.x() + 0.5, position.y() + style.height(), position.z() + 0.5));
    }
}
