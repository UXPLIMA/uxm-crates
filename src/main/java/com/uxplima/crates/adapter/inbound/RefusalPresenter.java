package com.uxplima.crates.adapter.inbound;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.outbound.Effects;
import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.DeliverRewards;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.reward.PendingReward;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class RefusalPresenter {

    private final Messages messages;
    private final Styler styler;
    private final PluginSettings settings;
    private final CrateCatalog crates;
    private final KeyCatalog keys;

    private final Effects effects;

    public RefusalPresenter(
            Messages messages,
            Styler styler,
            PluginSettings settings,
            CrateCatalog crates,
            KeyCatalog keys,
            Effects effects) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.effects = Objects.requireNonNull(effects, "effects");
    }

    public void refuse(Player player, OpenCrate.Outcome.Refused refused, CrateId crate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(refused, "refused");
        Objects.requireNonNull(crate, "crate");
        Optional<Crate> found = crates.find(crate);
        switch (refused.reason()) {
            case UNKNOWN_CRATE -> messages.send(player, Keys.CRATE_UNKNOWN, Text.placeholder("crate", crate.value()));
            case NO_PERMISSION -> messages.send(player, Keys.OPEN_NO_PERMISSION);
            case REQUIREMENTS -> messages.send(player, Keys.OPEN_REQUIREMENTS);
            case PROTECTED_LAND -> messages.send(player, Keys.OPEN_PROTECTED_LAND);
            case WRONG_WORLD -> messages.send(player, Keys.OPEN_WRONG_WORLD);
            case ON_COOLDOWN ->
                messages.send(
                        player, Keys.OPEN_ON_COOLDOWN, Text.component("time", waiting(player, refused.waiting())));
            case ONCE_ONLY -> messages.send(player, Keys.OPEN_ONCE_ONLY);
            case NO_KEY ->
                messages.send(
                        player,
                        Keys.OPEN_NO_KEY,
                        Text.placeholder(
                                "amount",
                                found.map(one -> String.valueOf(one.key().amount()))
                                        .orElse("1")),
                        Text.component("key", keyName(player, found)));
            case CANNOT_PAY -> messages.send(player, Keys.OPEN_CANNOT_PAY);
            case NOTHING_TO_GIVE -> messages.send(player, Keys.OPEN_NOTHING_TO_GIVE);
        }
        push(player);
    }

    private Component keyName(Player player, Optional<Crate> crate) {
        return crate.flatMap(one ->
                        keys.find(one.key().key()).map(key -> Texts.of(styler, key.name(), messages.localeOf(player))))
                .orElseGet(() ->
                        Component.text(crate.map(one -> one.key().key().value()).orElse("")));
    }

    public void milestoneReached(
            Player player, Optional<CrateId> crate, com.uxplima.crates.domain.milestone.Milestone reached) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(reached, "reached");
        if (crate.isEmpty()) {
            messages.send(
                    player,
                    Keys.MILESTONE_REACHED_EVERY_CRATE,
                    Text.placeholder("openings", String.valueOf(reached.openings())));
            return;
        }
        messages.send(
                player,
                Keys.MILESTONE_REACHED,
                Text.placeholder("openings", String.valueOf(reached.openings())),
                Text.component("crate", crateName(player, crate.get())));
    }

    private Component crateName(Player player, CrateId crate) {
        return crates.find(crate)
                .map(found -> Texts.of(styler, found.name(), messages.localeOf(player)))
                .orElseGet(() -> Component.text(crate.value()));
    }

    public void alreadyOpening(Player player) {
        messages.send(player, Keys.OPEN_ALREADY);
    }

    public void internalError(Player player) {
        messages.send(player, Keys.COMMAND_INTERNAL_ERROR);
    }

    public void delivered(Player player, PendingReward row, DeliverRewards.Result result) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(row, "row");
        switch (result) {
            case DELIVERED ->
                messages.send(
                        player,
                        Keys.OPEN_WON,
                        Text.component("reward", Texts.of(styler, row.name(), messages.localeOf(player))));
            case NO_ROOM, PARTIAL ->
                messages.send(
                        player,
                        Keys.PENDING_STORED,
                        Text.component("reward", Texts.of(styler, row.name(), messages.localeOf(player))));
            case GONE -> messages.send(player, Keys.PENDING_GONE);
        }
    }

    private void push(Player player) {
        PluginSettings.Pushback pushback = settings.current().pushback();
        effects.run(player, pushback.actions());
        if (pushback.velocity() <= 0) {
            return;
        }
        Location standing = player.getLocation();
        if (standing == null) {
            return;
        }
        Vector away = standing.getDirection().multiply(-pushback.velocity()).setY(0.2);
        player.setVelocity(away);
    }

    private Component waiting(Player player, Optional<Duration> left) {
        return left.map(duration -> TimeText.of(messages, player, duration)).orElseGet(Component::empty);
    }
}
