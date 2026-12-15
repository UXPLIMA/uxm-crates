package com.uxplima.crates.adapter.inbound;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.crates.adapter.outbound.EnvoyFiles;
import com.uxplima.crates.adapter.outbound.LinkTools;
import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.CountRerolls;
import com.uxplima.crates.application.ManageKeys;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.Cooldowns;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.LandAccess;
import com.uxplima.crates.application.port.OpeningLog;
import com.uxplima.crates.application.port.WinCounts;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.envoy.Envoy;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.crates.domain.key.KeyLedgerEntry;
import com.uxplima.crates.domain.log.OpeningRecord;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class CrateAdministration {

    private static final int REACH = 6;

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Styler styler;
    private final ManageKeys keys;
    private final CrateCatalog crates;
    private final Cooldowns cooldowns;
    private final WinCounts wins;
    private final CountRerolls rerolls;
    private final OpeningLog log;
    private final LandAccess land;
    private final PluginSettings settings;

    private final LinkTools linkTools;

    private final EnvoyFiles envoys;

    private final EnvoyRuns runs;

    private final EnvoyTimer timer;

    private final Runnable decorationsChanged;

    public CrateAdministration(
            Server server,
            Scheduler scheduler,
            Messages messages,
            Styler styler,
            ManageKeys keys,
            CrateCatalog crates,
            Cooldowns cooldowns,
            WinCounts wins,
            CountRerolls rerolls,
            OpeningLog log,
            LandAccess land,
            PluginSettings settings,
            LinkTools linkTools,
            EnvoyFiles envoys,
            EnvoyRuns runs,
            EnvoyTimer timer,
            Runnable decorationsChanged) {
        this.decorationsChanged = Objects.requireNonNull(decorationsChanged, "decorationsChanged");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.wins = Objects.requireNonNull(wins, "wins");
        this.rerolls = Objects.requireNonNull(rerolls, "rerolls");
        this.log = Objects.requireNonNull(log, "log");
        this.land = Objects.requireNonNull(land, "land");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.linkTools = Objects.requireNonNull(linkTools, "linkTools");
        this.envoys = Objects.requireNonNull(envoys, "envoys");
        this.runs = Objects.requireNonNull(runs, "runs");
        this.timer = Objects.requireNonNull(timer, "timer");
    }

    public void giveKey(CommandSender sender, String player, String key, int amount) {
        withKey(
                sender,
                key,
                id -> withPlayer(
                        sender,
                        player,
                        target -> scheduler.async(() -> {
                            keys.give(target, id, amount, sender.getName());
                            say(sender, Keys.KEY_GIVEN, player, key, amount);
                            tell(target, id, amount);
                        })));
    }

    public void giveKeyItem(CommandSender sender, String player, String key, int amount) {
        withKey(
                sender,
                key,
                id -> withPlayer(sender, player, target -> {
                    Player online = server.getPlayer(target);
                    if (online == null) {
                        scheduler.async(() -> {
                            keys.holdBack(target, id, amount);
                            say(sender, Keys.KEY_GIVEN_ITEM_PARTLY, player, key, amount);
                        });
                        return;
                    }
                    scheduler.entity(online, () -> {
                        int leftOver = keys.giveItem(target, id, amount);
                        say(sender, Keys.KEY_GIVEN_ITEM, player, key, amount);
                        if (leftOver > 0) {
                            say(sender, Keys.KEY_GIVEN_ITEM_PARTLY, player, key, leftOver);
                        }
                        messages.send(
                                online,
                                Keys.KEY_RECEIVED,
                                Text.placeholder("amount", String.valueOf(amount - leftOver)),
                                Text.placeholder("key", key));
                    });
                }));
    }

    public void takeKey(CommandSender sender, String player, String key, int amount) {
        withKey(
                sender,
                key,
                id -> withPlayer(
                        sender,
                        player,
                        target -> scheduler.async(() -> {
                            if (!keys.take(target, id, amount, sender.getName())) {
                                messages.send(sender, Keys.KEY_NOT_ENOUGH, Text.placeholder("player", player));
                                return;
                            }
                            say(sender, Keys.KEY_TAKEN, player, key, amount);
                        })));
    }

    public void setKey(CommandSender sender, String player, String key, int amount) {
        withKey(
                sender,
                key,
                id -> withPlayer(
                        sender,
                        player,
                        target -> scheduler.async(() -> {
                            keys.set(target, id, amount, sender.getName());
                            say(sender, Keys.KEY_SET, player, key, amount);
                        })));
    }

    public void giveAll(CommandSender sender, String key, int amount) {
        withKey(sender, key, id -> {
            List<UUID> online =
                    server.getOnlinePlayers().stream().map(Player::getUniqueId).toList();
            scheduler.async(() -> {
                for (UUID target : online) {
                    keys.give(target, id, amount, sender.getName());
                    tell(target, id, amount);
                }
                messages.send(
                        sender,
                        Keys.KEY_GIVE_ALL,
                        Text.placeholder("amount", String.valueOf(amount)),
                        Text.placeholder("key", key),
                        Text.placeholder("count", String.valueOf(online.size())));
            });
        });
    }

    public void ledger(CommandSender sender, String player) {
        withPlayer(
                sender,
                player,
                target -> scheduler.async(() -> {
                    List<KeyLedgerEntry> rows =
                            keys.ledgerOf(target, settings.current().ledgerPageSize());
                    if (rows.isEmpty()) {
                        messages.send(sender, Keys.LEDGER_EMPTY);
                        return;
                    }
                    messages.send(sender, Keys.LEDGER_HEADER, Text.placeholder("player", player));
                    for (KeyLedgerEntry row : rows) {
                        messages.send(
                                sender,
                                Keys.LEDGER_ROW,
                                Text.placeholder("when", settings.current().when(row.at())),
                                Text.component("movement", messages.render(sender, CrateWords.of(row.movement()))),
                                Text.placeholder("amount", String.valueOf(row.amount())),
                                Text.placeholder("key", row.key().value()),
                                Text.placeholder("source", row.source()));
                    }
                }));
    }

    public void place(Player operator, String crate) {
        Block block = operator.getTargetBlockExact(REACH);
        if (block == null) {
            messages.send(operator, Keys.PLACE_NO_BLOCK);
            return;
        }
        placeAt(operator, crate, block);
    }

    public void placeAt(Player operator, String crate, Block block) {
        Objects.requireNonNull(block, "block");
        Optional<Crate> found = crates.find(new CrateId(crate));
        if (found.isEmpty()) {
            messages.send(operator, Keys.CRATE_UNKNOWN, Text.placeholder("crate", crate));
            return;
        }
        WorldPosition position = CrateFlow.positionOf(block.getLocation());
        if (!land.mayPlace(operator.getUniqueId(), position)) {
            messages.send(operator, Keys.PLACE_PROTECTED);
            return;
        }
        scheduler.async(() -> {
            crates.addPosition(new CrateId(crate), position);
            decorationsChanged.run();
            messages.send(
                    operator,
                    Keys.PLACE_DONE,
                    Text.placeholder("crate", crate),
                    Text.placeholder("position", position.written()));
        });
    }

    public void remove(Player operator) {
        Block block = operator.getTargetBlockExact(REACH);
        if (block == null) {
            messages.send(operator, Keys.PLACE_NO_BLOCK);
            return;
        }
        removeAt(operator, block);
    }

    public void startEnvoy(CommandSender sender, String envoy) {
        Objects.requireNonNull(envoy, "envoy");
        if (envoys.find(envoy).isEmpty()) {
            messages.send(sender, Keys.ENVOY_UNKNOWN, Text.placeholder("envoy", envoy));
            return;
        }
        if (!runs.start(envoy)) {
            messages.send(sender, Keys.ENVOY_ALREADY_RUNNING, envoyName(sender, envoy));
            return;
        }
        timer.ran(envoy);
        messages.send(sender, Keys.ENVOY_STARTED, envoyName(sender, envoy));
    }

    public void stopEnvoy(CommandSender sender, String envoy) {
        Objects.requireNonNull(envoy, "envoy");
        if (envoys.find(envoy).isEmpty()) {
            messages.send(sender, Keys.ENVOY_UNKNOWN, Text.placeholder("envoy", envoy));
            return;
        }
        if (!runs.stop(envoy)) {
            messages.send(sender, Keys.ENVOY_NOT_RUNNING, envoyName(sender, envoy));
            return;
        }
        messages.send(sender, Keys.ENVOY_STOPPED, envoyName(sender, envoy));
    }

    public void forced(CommandSender sender, String player, String crate) {
        messages.send(
                sender,
                Keys.OPEN_FORCED,
                Text.placeholder("player", player),
                crates.find(new CrateId(crate))
                        .map(found ->
                                Text.component("crate", Texts.of(styler, found.name(), messages.localeOf(sender))))
                        .orElseGet(() -> Text.placeholder("crate", crate)));
    }

    private TagResolver envoyName(CommandSender sender, String envoy) {
        return envoys.find(envoy)
                .map(found -> Text.component("envoy", Texts.of(styler, found.name(), messages.localeOf(sender))))
                .orElseGet(() -> Text.placeholder("envoy", envoy));
    }

    public void listEnvoys(CommandSender sender) {
        List<Envoy> all = envoys.all();
        if (all.isEmpty()) {
            messages.send(sender, Keys.ENVOY_LIST_EMPTY);
            return;
        }
        messages.send(sender, Keys.ENVOY_LIST_HEADER);
        for (Envoy envoy : all) {
            boolean live = runs.isRunning(envoy.id());
            messages.send(
                    sender,
                    Keys.ENVOY_LIST_ROW,
                    Text.placeholder("envoy", envoy.id()),
                    Text.component(
                            "state",
                            messages.render(sender, live ? Keys.ENVOY_STATE_RUNNING : Keys.ENVOY_STATE_WAITING)),
                    Text.component("next", nextOf(sender, envoy)));
        }
    }

    private Component nextOf(CommandSender sender, Envoy envoy) {
        return timer.waitFor(envoy.id())
                .map(left -> TimeText.of(messages, sender, left))
                .orElseGet(() -> messages.render(sender, Keys.ENVOY_NEXT_NEVER));
    }

    public void giveLinkTool(Player operator, String crate) {
        Optional<Crate> found = crates.find(new CrateId(crate));
        if (found.isEmpty()) {
            messages.send(operator, Keys.CRATE_UNKNOWN, Text.placeholder("crate", crate));
            return;
        }
        ItemStack tool = linkTools.build(settings.current().linkTool(), found.get(), messages.localeOf(operator));
        HumanEntity holder = operator;
        if (!holder.getInventory().addItem(tool).isEmpty()) {
            messages.send(operator, Keys.TOOL_NO_ROOM);
            return;
        }
        messages.send(operator, Keys.TOOL_GIVEN, Text.placeholder("crate", crate));
    }

    public void removeAt(Player operator, Block block) {
        Objects.requireNonNull(block, "block");
        WorldPosition position = CrateFlow.positionOf(block.getLocation());
        scheduler.async(() -> {
            Optional<CrateId> removed = crates.removePosition(position);
            if (removed.isEmpty()) {
                messages.send(operator, Keys.PLACE_NOTHING_THERE);
                return;
            }
            decorationsChanged.run();
            messages.send(
                    operator,
                    Keys.PLACE_REMOVED,
                    Text.placeholder("crate", removed.get().value()));
        });
    }

    public void resetCooldown(CommandSender sender, String player, String crate) {
        withPlayer(
                sender,
                player,
                target -> scheduler.async(() -> {
                    cooldowns.clear(target, new CrateId(crate));
                    messages.send(
                            sender,
                            Keys.RESET_COOLDOWN,
                            Text.placeholder("player", player),
                            Text.placeholder("crate", crate));
                }));
    }

    public void resetPlayerLimit(CommandSender sender, String player, String crate) {
        Optional<Crate> found = crates.find(new CrateId(crate));
        if (found.isEmpty()) {
            messages.send(sender, Keys.CRATE_UNKNOWN, Text.placeholder("crate", crate));
            return;
        }
        withPlayer(
                sender,
                player,
                target -> scheduler.async(() -> {
                    for (Reward reward : found.get().rewards().rewards()) {
                        wins.resetPlayer(target, reward.id());
                    }
                    messages.send(
                            sender,
                            Keys.RESET_PLAYER_LIMIT,
                            Text.placeholder("player", player),
                            Text.placeholder("crate", crate));
                }));
    }

    public void resetGlobalLimit(CommandSender sender, String crate) {
        Optional<Crate> found = crates.find(new CrateId(crate));
        if (found.isEmpty()) {
            messages.send(sender, Keys.CRATE_UNKNOWN, Text.placeholder("crate", crate));
            return;
        }
        scheduler.async(() -> {
            for (Reward reward : found.get().rewards().rewards()) {
                wins.resetGlobal(reward.id());
            }
            messages.send(sender, Keys.RESET_GLOBAL_LIMIT, Text.placeholder("crate", crate));
        });
    }

    public void grantReroll(CommandSender sender, String player, int amount) {
        withPlayer(
                sender,
                player,
                target -> scheduler.async(() -> {
                    int now = rerolls.grant(target, amount);
                    messages.send(
                            sender,
                            Keys.REROLL_GRANTED,
                            Text.placeholder("player", player),
                            Text.placeholder("amount", String.valueOf(now)));
                }));
    }

    public void readLog(CommandSender sender, String field, String value) {
        OpeningLog.Filter filter = filterOf(field, value, settings.current().logPageSize());
        scheduler.async(() -> {
            List<OpeningRecord> rows = log.query(filter);
            if (rows.isEmpty()) {
                messages.send(sender, Keys.LOG_EMPTY);
                return;
            }
            messages.send(sender, Keys.LOG_HEADER, Text.placeholder("filter", field + " " + value));
            for (OpeningRecord row : rows) {
                messages.send(
                        sender,
                        Keys.LOG_ROW,
                        Text.placeholder("when", settings.current().when(row.at())),
                        Text.placeholder("player", nameOf(row.player())),
                        Text.placeholder("reward", row.reward().value()),
                        Text.placeholder("chance", String.valueOf(row.chance())));
            }
        });
    }

    public OpeningLog.Filter filterFor(String field, String value) {
        return filterOf(field, value, settings.current().logPageSize());
    }

    private static OpeningLog.Filter filterOf(String field, String value, int limit) {
        return switch (field.toLowerCase(Locale.ROOT)) {
            case "player" -> new OpeningLog.Filter(value, "", "", limit, 0);
            case "crate" -> new OpeningLog.Filter("", value, "", limit, 0);
            case "reward" -> new OpeningLog.Filter("", "", value, limit, 0);
            default -> OpeningLog.Filter.page(limit, 0);
        };
    }

    private void say(CommandSender sender, Keys key, String player, String keyId, int amount) {
        messages.send(
                sender,
                key,
                Text.placeholder("player", player),
                Text.placeholder("key", keyId),
                Text.placeholder("amount", String.valueOf(amount)));
    }

    private void tell(UUID target, KeyId key, int amount) {
        Player online = server.getPlayer(target);
        if (online == null || amount == 0) {
            return;
        }
        Component name = keys.definition(key)
                .map(found -> Texts.of(styler, found.name(), messages.localeOf(online)))
                .orElseGet(() -> Component.text(key.value()));
        scheduler.entity(
                online,
                () -> messages.send(
                        online,
                        Keys.KEY_RECEIVED,
                        Text.placeholder("amount", String.valueOf(amount)),
                        Text.component("key", name)));
    }

    private void withPlayer(CommandSender sender, String name, java.util.function.Consumer<UUID> work) {
        Player online = server.getPlayer(name);
        if (online != null) {
            work.accept(online.getUniqueId());
            return;
        }
        OfflinePlayer offline = server.getOfflinePlayer(name);
        if (!offline.hasPlayedBefore()) {
            messages.send(sender, Keys.PLAYER_UNKNOWN, Text.placeholder("player", name));
            return;
        }
        work.accept(offline.getUniqueId());
    }

    public void sendKey(CommandSender sender, String player, String key, int amount) {
        if (amount < 1) {
            messages.send(sender, Keys.KEY_SEND_NONE);
            return;
        }
        withKey(sender, key, id -> {
            if (!keys.definition(id).map(KeyDefinition::tradeable).orElse(false)) {
                messages.send(sender, Keys.KEY_NOT_TRADEABLE, Text.placeholder("key", key));
                return;
            }
            sendTo(sender, player, key, id, amount);
        });
    }

    private void sendTo(CommandSender sender, String player, String key, KeyId id, int amount) {
        UUID from = sender instanceof Player who ? who.getUniqueId() : null;
        if (from == null) {
            messages.send(sender, Keys.PLAYER_ONLY);
            return;
        }
        Player online = server.getPlayer(player);
        OfflinePlayer offline = online != null ? online : server.getOfflinePlayer(player);
        if (online == null && !offline.hasPlayedBefore()) {
            messages.send(sender, Keys.KEY_SEND_UNKNOWN_PLAYER, Text.placeholder("player", player));
            return;
        }
        UUID to = offline.getUniqueId();
        if (from.equals(to)) {
            messages.send(sender, Keys.KEY_SEND_YOURSELF);
            return;
        }
        scheduler.async(() -> {
            if (!keys.transfer(from, to, id, amount, sender.getName())) {
                messages.send(sender, Keys.KEY_SEND_NONE);
                return;
            }
            say(sender, Keys.KEY_SENT, player, key, amount);
            Player receiver = server.getPlayer(to);
            if (receiver != null) {
                messages.send(
                        receiver,
                        Keys.KEY_SENT_TO_YOU,
                        Text.placeholder("player", sender.getName()),
                        Text.placeholder("key", key),
                        Text.placeholder("amount", String.valueOf(amount)));
            }
        });
    }

    private void withKey(CommandSender sender, String key, java.util.function.Consumer<KeyId> work) {
        KeyId id = new KeyId(key);
        if (keys.definition(id).isEmpty()) {
            messages.send(sender, Keys.KEY_UNKNOWN, Text.placeholder("key", key));
            return;
        }
        work.accept(id);
    }

    private String nameOf(UUID player) {
        OfflinePlayer offline = server.getOfflinePlayer(player);
        String name = offline.getName();
        return name == null ? player.toString() : name;
    }
}
