package com.uxplima.crates.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.crates.adapter.inbound.CrateAdministration;
import com.uxplima.crates.adapter.inbound.CrateFlow;
import com.uxplima.crates.adapter.inbound.MigrationPresenter;
import com.uxplima.crates.adapter.inbound.gui.EditorHome;
import com.uxplima.crates.adapter.inbound.gui.InfoWindows;
import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthLines;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmcrates", description = "Manage the crates")
public final class AdminCommand {

    public static final String KEY = "uxmcrates";

    private final PluginSettings settings;
    private final Messages messages;
    private final LanguageChoices choices;
    private final CrateAdministration administration;
    private final InfoWindows info;

    @Nullable private final EditorHome editor;

    private final MigrationPresenter migrations;
    private final CrateFlow flow;
    private final Server server;

    private final java.util.function.Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health;

    private final com.uxplima.uxmlib.scheduler.Scheduler scheduler;
    private final String version;

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            LanguageChoices choices,
            CrateAdministration administration,
            InfoWindows info,
            @Nullable EditorHome editor,
            MigrationPresenter migrations,
            CrateFlow flow,
            Server server,
            String version,
            java.util.function.Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health,
            com.uxplima.uxmlib.scheduler.Scheduler scheduler) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.administration = Objects.requireNonNull(administration, "administration");
        this.info = Objects.requireNonNull(info, "info");
        this.editor = editor;
        this.migrations = Objects.requireNonNull(migrations, "migrations");
        this.flow = Objects.requireNonNull(flow, "flow");
        this.server = Objects.requireNonNull(server, "server");
        this.version = Objects.requireNonNull(version, "version");
        this.health = Objects.requireNonNull(health, "health");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @FromConfig(value = "key", fallbackName = "key", description = "Manage keys")
    @Permission("uxmcrates.admin.key")
    public void keyBranch(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "key-give", fallbackName = "key give", description = "Give a player keys")
    @Permission("uxmcrates.admin.key.give")
    public void keyGive(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("key") @SuggestUsing(KeySuggestions.KEY) String key,
            @Arg("amount") int amount) {
        administration.giveKey(sender.bukkit(), player, key, amount);
    }

    @FromConfig(value = "key-giveitem", fallbackName = "key giveitem", description = "Give a player a key as an item")
    @Permission("uxmcrates.admin.key.giveitem")
    public void keyGiveItem(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("key") @SuggestUsing(KeySuggestions.KEY) String key,
            @Arg("amount") int amount) {
        administration.giveKeyItem(sender.bukkit(), player, key, amount);
    }

    @FromConfig(value = "key-take", fallbackName = "key take", description = "Take keys from a player")
    @Permission("uxmcrates.admin.key.take")
    public void keyTake(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("key") @SuggestUsing(KeySuggestions.KEY) String key,
            @Arg("amount") int amount) {
        administration.takeKey(sender.bukkit(), player, key, amount);
    }

    @FromConfig(value = "key-set", fallbackName = "key set", description = "Set how many keys a player has")
    @Permission("uxmcrates.admin.key.set")
    public void keySet(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("key") @SuggestUsing(KeySuggestions.KEY) String key,
            @Arg("amount") int amount) {
        administration.setKey(sender.bukkit(), player, key, amount);
    }

    @FromConfig(value = "key-giveall", fallbackName = "key giveall", description = "Give keys to everyone online")
    @Permission("uxmcrates.admin.key.giveall")
    public void keyGiveAll(
            Sender sender, @Arg("key") @SuggestUsing(KeySuggestions.KEY) String key, @Arg("amount") int amount) {
        administration.giveAll(sender.bukkit(), key, amount);
    }

    @FromConfig(
            value = "key-giveoffline",
            fallbackName = "key giveoffline",
            description = "Give keys to an offline player")
    @Permission("uxmcrates.admin.key.giveoffline")
    public void keyGiveOffline(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("key") @SuggestUsing(KeySuggestions.KEY) String key,
            @Arg("amount") int amount) {
        administration.giveKey(sender.bukkit(), player, key, amount);
    }

    @FromConfig(value = "key-ledger", fallbackName = "key ledger", description = "Show a player's key history")
    @Permission("uxmcrates.admin.key.ledger")
    public void keyLedger(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player) {
        administration.ledger(sender.bukkit(), player);
    }

    @FromConfig(value = "place", fallbackName = "place", description = "Put a crate on the block you are looking at")
    @Permission("uxmcrates.admin.place")
    @PlayerOnly
    public void place(Sender sender, @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        administration.place(player(sender), crate);
    }

    @FromConfig(value = "envoy-start", fallbackName = "envoy start", description = "Start an envoy now")
    @Permission("uxmcrates.admin.envoy")
    public void envoyStart(Sender sender, @Arg("envoy") @SuggestUsing(EnvoySuggestions.KEY) String envoy) {
        administration.startEnvoy(sender.bukkit(), envoy);
    }

    @FromConfig(value = "envoy-stop", fallbackName = "envoy stop", description = "Stop a running envoy")
    @Permission("uxmcrates.admin.envoy")
    public void envoyStop(Sender sender, @Arg("envoy") @SuggestUsing(EnvoySuggestions.KEY) String envoy) {
        administration.stopEnvoy(sender.bukkit(), envoy);
    }

    @FromConfig(
            value = "envoy-list",
            fallbackName = "envoy list",
            description = "List the envoys and when they run next")
    @Permission("uxmcrates.admin.envoy")
    public void envoyList(Sender sender) {
        administration.listEnvoys(sender.bukkit());
    }

    @FromConfig(value = "tool", fallbackName = "tool", description = "Get the tool that links blocks to a crate")
    @Permission("uxmcrates.admin.place")
    @PlayerOnly
    public void tool(Sender sender, @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        administration.giveLinkTool(player(sender), crate);
    }

    @FromConfig(
            value = "remove",
            fallbackName = "remove",
            description = "Take the crate off the block you are looking at")
    @Permission("uxmcrates.admin.remove")
    @PlayerOnly
    public void remove(Sender sender) {
        administration.remove(player(sender));
    }

    @FromConfig(
            value = "forceopen",
            fallbackName = "forceopen",
            description = "Open a crate for a player without a key")
    @Permission("uxmcrates.admin.forceopen")
    public void forceOpen(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        Player target = server.getPlayer(player);
        if (target == null) {
            messages.send(sender.bukkit(), Keys.PLAYER_ONLY);
            return;
        }
        flow.open(
                target, OpenCrate.Request.forced(target.getUniqueId(), new CrateId(crate)), java.util.Optional.empty());
        administration.forced(sender.bukkit(), player, crate);
    }

    @FromConfig(value = "reset", fallbackName = "reset", description = "Reset a limit or a cooldown")
    @Permission("uxmcrates.admin.reset")
    public void resetBranch(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(
            value = "reset-cooldown",
            fallbackName = "reset cooldown",
            description = "Clear a player's cooldown on a crate")
    @Permission("uxmcrates.admin.reset.cooldown")
    public void resetCooldown(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        administration.resetCooldown(sender.bukkit(), player, crate);
    }

    @FromConfig(
            value = "reset-player-limit",
            fallbackName = "reset player-limit",
            description = "Clear a player's win counts on a crate")
    @Permission("uxmcrates.admin.reset.player-limit")
    public void resetPlayerLimit(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        administration.resetPlayerLimit(sender.bukkit(), player, crate);
    }

    @FromConfig(
            value = "reset-global-limit",
            fallbackName = "reset global-limit",
            description = "Clear the server's win counts on a crate")
    @Permission("uxmcrates.admin.reset.global-limit")
    public void resetGlobalLimit(Sender sender, @Arg("crate") @SuggestUsing(CrateSuggestions.KEY) String crate) {
        administration.resetGlobalLimit(sender.bukkit(), crate);
    }

    @FromConfig(value = "reroll", fallbackName = "reroll", description = "Manage rerolls")
    @Permission("uxmcrates.admin.reroll")
    public void rerollBranch(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "reroll-give", fallbackName = "reroll give", description = "Give a player rerolls")
    @Permission("uxmcrates.admin.reroll.give")
    public void rerollGive(
            Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player, @Arg("amount") int amount) {
        administration.grantReroll(sender.bukkit(), player, amount);
    }

    @FromConfig(value = "log", fallbackName = "log", description = "Search the log")
    @Permission("uxmcrates.admin.log")
    public void log(Sender sender, @Arg("field") String field, @Arg("value") String value) {
        if (sender.bukkit() instanceof Player viewer) {
            info.openLog(viewer, administration.filterFor(field, value), field + " " + value);
            return;
        }
        administration.readLog(sender.bukkit(), field, value);
    }

    @Subcommand("")
    @Permission("uxmcrates.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "editor", fallbackName = "editor", description = "Edit crates and keys in game")
    @Permission("uxmcrates.admin.editor")
    @PlayerOnly
    public void editor(Sender sender) {
        if (editor == null) {
            messages.send(sender.bukkit(), Keys.EDITOR_OFF);
            return;
        }
        editor.open(player(sender));
    }

    @FromConfig(value = "migrate", fallbackName = "migrate", description = "Import crates from another plugin")
    @Permission("uxmcrates.admin.migrate")
    public void migrate(Sender sender, @Arg("plugin") @SuggestUsing(MigrationSuggestions.KEY) String plugin) {
        migrations.migrate(sender.bukkit(), plugin);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Reload every file")
    @Permission("uxmcrates.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "doctor", fallbackName = "doctor", description = "Check the plugin and list any problem")
    @Permission("uxmcrates.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        HealthLines lines = new HealthLines(messages, Keys.DOCTOR_CHECKS);
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.component("check", lines.name(sender.bukkit(), entry)),
                    Text.component("said", lines.said(sender.bukkit(), entry)));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Show the plugin version")
    @Permission("uxmcrates.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "lang", fallbackName = "lang", description = "Show your language and the ones you can pick")
    @Permission("uxmcrates.language")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = player(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", available(player)));
    }

    @FromConfig(value = "lang-set", fallbackName = "lang set", description = "Choose the language you read")
    @Permission("uxmcrates.language")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = choices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", available(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        choices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @FromConfig(value = "lang-reset", fallbackName = "lang reset", description = "Go back to your game's language")
    @Permission("uxmcrates.language")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        choices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set another player's language")
    @Permission("uxmcrates.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer().set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear another player's language choice")
    @Permission("uxmcrates.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer().reset(sender.bukkit(), name);
    }

    private LanguageOfAnotherPlayer anotherPlayer() {
        return new LanguageOfAnotherPlayer(
                messages, choices, () -> settings.current().language().forcedLocale());
    }

    private Component available(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                choices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = settings.current().language().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
