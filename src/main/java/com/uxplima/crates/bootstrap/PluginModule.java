package com.uxplima.crates.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.crates.adapter.inbound.CrateAdministration;
import com.uxplima.crates.adapter.inbound.CrateFlow;
import com.uxplima.crates.adapter.inbound.EnvoyEffects;
import com.uxplima.crates.adapter.inbound.EnvoyPositions;
import com.uxplima.crates.adapter.inbound.EnvoyRuns;
import com.uxplima.crates.adapter.inbound.EnvoyTimer;
import com.uxplima.crates.adapter.inbound.MigrationPresenter;
import com.uxplima.crates.adapter.inbound.OpeningEffects;
import com.uxplima.crates.adapter.inbound.OpeningLocks;
import com.uxplima.crates.adapter.inbound.RefusalPresenter;
import com.uxplima.crates.adapter.inbound.command.AdminCommand;
import com.uxplima.crates.adapter.inbound.command.CrateSuggestions;
import com.uxplima.crates.adapter.inbound.command.CratesCommand;
import com.uxplima.crates.adapter.inbound.command.EnvoySuggestions;
import com.uxplima.crates.adapter.inbound.command.KeySuggestions;
import com.uxplima.crates.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.crates.adapter.inbound.command.MigrationSuggestions;
import com.uxplima.crates.adapter.inbound.gui.CrateEditor;
import com.uxplima.crates.adapter.inbound.gui.CrateWindows;
import com.uxplima.crates.adapter.inbound.gui.EditorHome;
import com.uxplima.crates.adapter.inbound.gui.EditorLayouts;
import com.uxplima.crates.adapter.inbound.gui.GapIcon;
import com.uxplima.crates.adapter.inbound.gui.InfoWindows;
import com.uxplima.crates.adapter.inbound.gui.KeyEditor;
import com.uxplima.crates.adapter.inbound.gui.PreviewWindow;
import com.uxplima.crates.adapter.inbound.gui.RerollWindow;
import com.uxplima.crates.adapter.inbound.gui.RewardList;
import com.uxplima.crates.adapter.inbound.gui.RewardProperties;
import com.uxplima.crates.adapter.inbound.gui.RewardWindows;
import com.uxplima.crates.adapter.inbound.gui.Windows;
import com.uxplima.crates.adapter.inbound.listener.CrateBlockListener;
import com.uxplima.crates.adapter.inbound.listener.KeyCraftListener;
import com.uxplima.crates.adapter.inbound.listener.LanguageListener;
import com.uxplima.crates.adapter.inbound.listener.LinkToolListener;
import com.uxplima.crates.adapter.inbound.listener.PendingRewardListener;
import com.uxplima.crates.adapter.inbound.listener.PlayerPositions;
import com.uxplima.crates.adapter.inbound.listener.SeenListener;
import com.uxplima.crates.adapter.inbound.reveal.CrateHolograms;
import com.uxplima.crates.adapter.inbound.reveal.CrateIdleEffects;
import com.uxplima.crates.adapter.inbound.reveal.PacketLayer;
import com.uxplima.crates.adapter.inbound.reveal.RevealListener;
import com.uxplima.crates.adapter.outbound.AnimationFiles;
import com.uxplima.crates.adapter.outbound.BukkitPermissions;
import com.uxplima.crates.adapter.outbound.BukkitPhysicalKeys;
import com.uxplima.crates.adapter.outbound.BukkitRewardDelivery;
import com.uxplima.crates.adapter.outbound.ChatWinAnnouncer;
import com.uxplima.crates.adapter.outbound.ConditionCostGateway;
import com.uxplima.crates.adapter.outbound.ContentLines;
import com.uxplima.crates.adapter.outbound.CrateFiles;
import com.uxplima.crates.adapter.outbound.CrateKeyPayment;
import com.uxplima.crates.adapter.outbound.CrateWriter;
import com.uxplima.crates.adapter.outbound.CratesBoardText;
import com.uxplima.crates.adapter.outbound.CratesPlaceholders;
import com.uxplima.crates.adapter.outbound.CratesWallet;
import com.uxplima.crates.adapter.outbound.CurrencyBackend;
import com.uxplima.crates.adapter.outbound.Effects;
import com.uxplima.crates.adapter.outbound.EnvoyFiles;
import com.uxplima.crates.adapter.outbound.FileOpeningLog;
import com.uxplima.crates.adapter.outbound.KeyFiles;
import com.uxplima.crates.adapter.outbound.KeyItems;
import com.uxplima.crates.adapter.outbound.KeyRecipes;
import com.uxplima.crates.adapter.outbound.KeyWriter;
import com.uxplima.crates.adapter.outbound.LastWinners;
import com.uxplima.crates.adapter.outbound.LinkTools;
import com.uxplima.crates.adapter.outbound.PlayerTotals;
import com.uxplima.crates.adapter.outbound.PluginHealth;
import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.SeamLandAccess;
import com.uxplima.crates.adapter.outbound.ServerCurrencies;
import com.uxplima.crates.adapter.outbound.SharedRewards;
import com.uxplima.crates.adapter.outbound.SqlKeyStore;
import com.uxplima.crates.adapter.outbound.SqlOpeningLog;
import com.uxplima.crates.adapter.outbound.SqlOpeningState;
import com.uxplima.crates.adapter.outbound.SqlPendingRewards;
import com.uxplima.crates.adapter.outbound.SqlPlayerRows;
import com.uxplima.crates.adapter.outbound.SqlWinCounts;
import com.uxplima.crates.adapter.outbound.WalletRerollPurse;
import com.uxplima.crates.adapter.outbound.migration.DraftWriter;
import com.uxplima.crates.adapter.outbound.migration.Migrations;
import com.uxplima.crates.application.BulkOpen;
import com.uxplima.crates.application.CountRerolls;
import com.uxplima.crates.application.CountedOpenings;
import com.uxplima.crates.application.DeliverRewards;
import com.uxplima.crates.application.GrantMilestones;
import com.uxplima.crates.application.ManageKeys;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.application.PurgeQuietPlayers;
import com.uxplima.crates.application.ReadMilestones;
import com.uxplima.crates.application.ReadOdds;
import com.uxplima.crates.application.RerollOpening;
import com.uxplima.crates.application.RewardEligibility;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.KeyLedger;
import com.uxplima.crates.application.port.OpeningLog;
import com.uxplima.crates.domain.draw.RandomSource;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPresence;
import com.uxplima.uxmlib.board.BoardRecorder;
import com.uxplima.uxmlib.board.Leaderboard;
import com.uxplima.uxmlib.board.SqlBoardStore;
import com.uxplima.uxmlib.board.Standings;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimProviders;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.claim.ClaimSettings;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.config.ClasspathFiles;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.Guis;
import com.uxplima.uxmlib.gui.anvil.AnvilInput;
import com.uxplima.uxmlib.gui.input.TextInputInstaller;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.item.ItemConfig;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.binding.MenuPlaceholders;
import com.uxplima.uxmlib.menu.render.EditorRenderer;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";

    private static final List<String> EXAMPLE_FOLDERS = List.of("crates", "rewards", "envoys", "keys", "animations");

    private static final String MENUS = "menus";

    private static final String THEME_FOLDER = "uxmTheme";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private volatile Languages languages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable TaskHandle saveTask;

    private @Nullable Database database;
    private com.uxplima.uxmlib.storage.sql.@org.jspecify.annotations.Nullable StorageSettings storageOpened;

    private @Nullable Runnable unpublish;

    private @Nullable Menus menus;

    private @Nullable ClaimProvider claimSeam;

    private @Nullable AtomicInteger contentRefusals;

    private @Nullable TaskHandle purgeTask;

    private @Nullable TaskHandle retentionTask;

    private @Nullable TaskHandle boardTask;

    private @Nullable Leaderboard leaderboard;

    private @Nullable Standings standings;

    private @Nullable MenuListener menuClicks;

    private @Nullable Windows windows;

    private @Nullable CratesWallet crateWallet;

    private @Nullable CrateFiles crateFiles;

    private @Nullable KeyFiles keyFiles;

    private @Nullable SharedRewards rewardFiles;

    private @Nullable EnvoyFiles envoys;

    private @Nullable EnvoyRuns envoyRuns;

    private @Nullable EnvoyTimer envoyTimer;

    private @Nullable AnimationFiles animationFiles;

    private @Nullable KeyRecipes keyRecipes;

    private @Nullable TaskHandle totalsTask;

    private @Nullable CrateHolograms holograms;

    private @Nullable CrateIdleEffects idleEffects;

    private @Nullable AnvilInput anvil;

    private @Nullable Runnable uninstallTextInput;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.languages = readLanguages();
        useContentLines();
        settings.reload();
    }

    void wire() {
        ContentHooks.nameItemsInFiles(ContentHooks.customItems(plugin.getServer()));
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Path dataFolder = plugin.getDataFolder().toPath();
        Scheduler scheduler = new PaperScheduler(plugin);
        reportLanguageProblems();

        FilePlayerLanguages chosen = FilePlayerLanguages.loadedFrom(dataFolder.resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);

        Messages messages = new Messages(styledCatalog(), resolver);
        this.messages = messages;
        settings.afterReload(this::reload);
        Guis.install(plugin, scheduler);

        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());

        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(resolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());

        buildTheGraph(dataFolder, scheduler, messages, choices);
    }

    private void buildTheGraph(Path dataFolder, Scheduler scheduler, Messages messages, LanguageChoices choices) {
        Clock clock = Clock.systemUTC();
        AtomicInteger refused = new AtomicInteger();
        this.contentRefusals = refused;
        Consumer<String> problems = problem -> {
            refused.incrementAndGet();
            plugin.getSLF4JLogger().warn("{}", problem);
        };

        CratesWallet wallet = new CratesWallet(currencyBackends(problems));
        Effects effects =
                new Effects(plugin.getServer(), scheduler, wallet, plugin.getSLF4JLogger(), messages, styler());
        this.crateWallet = wallet;
        SharedRewards sharedRewards = new SharedRewards(dataFolder.resolve("rewards"), problems);
        this.rewardFiles = sharedRewards;
        CrateFiles crateFilesOnDisk = new CrateFiles(dataFolder.resolve("crates"), problems, wallet, sharedRewards);
        EnvoyPositions crates = new EnvoyPositions(crateFilesOnDisk);

        KeyFiles keys = new KeyFiles(dataFolder.resolve("keys"), problems);
        AnimationFiles animations = new AnimationFiles(dataFolder.resolve("animations"), problems);
        this.crateFiles = crateFilesOnDisk;
        this.keyFiles = keys;
        this.animationFiles = animations;
        readContent();

        Database openDatabase = openDatabase();
        this.database = openDatabase;

        SqlKeyStore keyStore = new SqlKeyStore(openDatabase, settings.current().storage());
        SqlOpeningState state =
                new SqlOpeningState(openDatabase, settings.current().storage());
        SqlBoardStore boardRows = new SqlBoardStore(
                openDatabase,
                settings.current().storage().table("board"),
                settings.current().storage().table("name"),
                plugin.getLogger());
        Leaderboard leaderboard =
                new Leaderboard(boardRows, List.of(CountedOpenings.OPENED), this::nameOf, settings::board, clock);
        Standings standings = new Standings(boardRows, leaderboard);
        this.leaderboard = leaderboard;
        this.standings = standings;
        BoardRecorder recorder = new BoardRecorder(boardRows, leaderboard, standings, scheduler::async, clock);
        CountedOpenings counted =
                new CountedOpenings(state, (player, opened) -> recorder.add(player, CountedOpenings.OPENED, opened));
        BoardPresence presence = new BoardPresence(standings, boardRows);
        plugin.getServer().getPluginManager().registerEvents(presence, plugin);
        presence.loadOnline(plugin.getServer().getOnlinePlayers(), scheduler::async);
        Duration boardEvery = settings.board().refresh();
        this.boardTask = scheduler.asyncTimer(Duration.ZERO, boardEvery, handle -> leaderboard.refresh());
        SqlWinCounts winCounts =
                new SqlWinCounts(openDatabase, settings.current().storage());
        SqlPendingRewards pending =
                new SqlPendingRewards(openDatabase, settings.current().storage());
        FileOpeningLog log = new FileOpeningLog(
                new SqlOpeningLog(openDatabase, settings.current().storage()),
                dataFolder,
                settings,
                plugin.getSLF4JLogger());

        KeyItems items = new KeyItems(plugin, styler());
        BukkitPermissions permissions = new BukkitPermissions(plugin.getServer());
        BukkitPhysicalKeys physical = new BukkitPhysicalKeys(plugin.getServer(), items, keys, messages::localeOf);
        ManageKeys manageKeys = new ManageKeys(keyStore, keyStore, keys, physical, pending, clock);
        CrateKeyPayment payment = new CrateKeyPayment(
                plugin.getServer(), scheduler, physical, keyStore, manageKeys, clock, plugin.getSLF4JLogger());
        ConditionCostGateway costs = new ConditionCostGateway(
                plugin.getServer(), scheduler, wallet, plugin.getSLF4JLogger(), messages, styler());
        ClaimProvider claims = claimProvider();
        this.claimSeam = claims;
        SeamLandAccess land = new SeamLandAccess(claims, plugin.getServer(), settings);

        RewardEligibility eligibility = new RewardEligibility(
                winCounts,
                permissions,
                clock,
                player -> settings.current().luck().of(node -> permissions.has(player, node)));
        OpenCrate open = new OpenCrate(
                crates,
                eligibility,
                payment,
                costs,
                state,
                counted,
                winCounts,
                pending,
                log,
                permissions,
                land,
                RandomSource.shared(),
                clock);
        DeliverRewards deliver = new DeliverRewards(
                pending, new BukkitRewardDelivery(plugin.getServer(), scheduler, items, wallet, messages::localeOf));
        BulkOpen bulk = new BulkOpen(open, crates, payment);
        ReadOdds odds = new ReadOdds(crates, eligibility);
        CountRerolls rerolls = new CountRerolls(
                state, permissions, new WalletRerollPurse(plugin.getServer(), wallet, plugin.getSLF4JLogger()));
        ReadMilestones milestoneProgress = new ReadMilestones(state, state);
        GrantMilestones milestones = new GrantMilestones(milestoneProgress, pending, clock);

        MenuBindings bindings = buildMenus(dataFolder, scheduler, messages);
        Windows openWindows = Objects.requireNonNull(windows, "windows");

        RerollOpening rerollDraw =
                new RerollOpening(eligibility, rerolls, winCounts, pending, log, RandomSource.shared(), clock);
        RerollWindow rerollWindow = new RerollWindow(
                bindings,
                openWindows,
                messages,
                styler(),
                rerolls,
                rerollDraw,
                permissions,
                settings,
                scheduler,
                plugin.getSLF4JLogger());

        RefusalPresenter refusals = new RefusalPresenter(messages, styler(), settings, crates, keys, effects);
        PlayerPositions positions = new PlayerPositions();

        OpeningLocks openingLocks = new OpeningLocks();
        CrateFlow flow = new CrateFlow(
                open,
                crates,
                deliver,
                animations,
                refusals,
                new ChatWinAnnouncer(plugin.getServer(), scheduler, messages, crates, settings),
                settings,
                messages,
                styler(),
                items,
                scheduler,
                BedrockDetector.forServer(plugin.getServer()),
                PacketLayer.bind(plugin.getSLF4JLogger()),
                RandomSource.shared(),
                milestones,
                rerollWindow,
                plugin.getSLF4JLogger(),
                positions,
                openingLocks,
                new OpeningEffects(effects, messages));

        PreviewWindow preview = new PreviewWindow(
                bindings, openWindows, messages, styler(), odds, settings, scheduler, plugin.getSLF4JLogger());
        CrateWindows list = new CrateWindows(
                bindings,
                openWindows,
                messages,
                styler(),
                crates,
                payment,
                state,
                permissions,
                flow,
                preview,
                scheduler,
                plugin.getSLF4JLogger());
        RewardWindows rewards = new RewardWindows(
                bindings,
                openWindows,
                messages,
                styler(),
                manageKeys,
                crates,
                pending,
                deliver,
                scheduler,
                effects,
                plugin.getSLF4JLogger());
        InfoWindows info = new InfoWindows(
                bindings,
                plugin.getServer(),
                openWindows,
                messages,
                styler(),
                crates,
                costs,
                milestoneProgress,
                milestones,
                log,
                settings,
                scheduler,
                plugin.getSLF4JLogger());
        EditorHome editor = settings.current().editorEnabled()
                ? buildEditor(dataFolder, bindings, openWindows, messages, crates, keys, scheduler)
                : null;
        readWindows();
        for (String unanswered : bindings.validate(openWindows.specs())) {
            plugin.getSLF4JLogger().warn("A window file names '{}', and nothing answers it.", unanswered);
        }

        plugin.getServer().getPluginManager().registerEvents(new CrateBlockListener(crates, flow, preview), plugin);
        plugin.getServer().getPluginManager().registerEvents(new RevealListener(), plugin);
        plugin.getServer().getPluginManager().registerEvents(openingLocks, plugin);
        plugin.getServer().getPluginManager().registerEvents(positions, plugin);

        PlayerTotals totals = new PlayerTotals(keyStore, state, state, pending, state, crates, clock);
        LastWinners winners = new LastWinners();
        flow.recordWinnersIn(winners);
        registerPlaceholders(clock, totals, winners, odds, milestoneProgress, crates, messages);
        plugin.getServer()
                .getPluginManager()
                .registerEvents(new PendingRewardListener(pending, messages, scheduler, preview, totals), plugin);
        SqlPlayerRows playerRows =
                new SqlPlayerRows(openDatabase, settings.current().storage());
        plugin.getServer().getPluginManager().registerEvents(new SeenListener(playerRows, scheduler, clock), plugin);
        KeyRecipes craftable =
                new KeyRecipes(plugin, keys, items, settings.current().defaultLocale(), problems);
        this.keyRecipes = craftable;
        craftable.reload();
        plugin.getServer()
                .getPluginManager()
                .registerEvents(new KeyCraftListener(craftable, keys, items, messages), plugin);
        startPurge(new PurgeQuietPlayers(playerRows, playerRows, clock), scheduler);
        startRetention(scheduler, log, keyStore, clock);
        CrateHolograms holograms = new CrateHolograms(
                crates,
                plugin.getServer(),
                scheduler,
                messages,
                styler(),
                totals,
                PacketLayer.bind(plugin.getSLF4JLogger()),
                clock,
                problems);
        holograms.draw();
        this.holograms = holograms;
        CrateIdleEffects idle = new CrateIdleEffects(
                crates,
                animations,
                plugin.getServer(),
                scheduler,
                messages,
                styler(),
                settings,
                PacketLayer.bind(plugin.getSLF4JLogger()),
                problems);
        idle.draw();
        this.idleEffects = idle;
        this.totalsTask = scheduler.globalTimer(
                Duration.ofSeconds(settings.current().placeholderRefreshSeconds()),
                Duration.ofSeconds(settings.current().placeholderRefreshSeconds()),
                handle -> refreshTotals(scheduler, totals));

        LinkTools linkTools = new LinkTools(plugin, styler());
        EnvoyFiles envoyFiles = new EnvoyFiles(dataFolder.resolve("envoys"), problems);
        envoyFiles.reload();
        this.envoys = envoyFiles;
        EnvoyRuns envoyRuns = new EnvoyRuns(
                envoyFiles,
                crates,
                crates,
                plugin.getServer(),
                scheduler,
                RandomSource.shared(),
                new EnvoyEffects(effects),
                holograms,
                clock);
        this.envoyRuns = envoyRuns;
        EnvoyTimer envoyTimer =
                new EnvoyTimer(envoyFiles, envoyRuns, scheduler, clock, java.time.ZoneId.systemDefault());
        this.envoyTimer = envoyTimer;
        envoyTimer.start();
        flow.whenCollected(envoyRuns::collected);
        CrateAdministration administration = new CrateAdministration(
                plugin.getServer(),
                scheduler,
                messages,
                styler(),
                manageKeys,
                crates,
                state,
                winCounts,
                rerolls,
                log,
                land,
                settings,
                linkTools,
                envoyFiles,
                envoyRuns,
                envoyTimer,
                () -> scheduler.global(this::redrawDecorations));
        plugin.getServer().getPluginManager().registerEvents(new LinkToolListener(linkTools, administration), plugin);

        Migrations migrationSources = buildMigrations(dataFolder, clock);
        MigrationPresenter migrations = new MigrationPresenter(
                migrationSources, messages, scheduler, contentChanged(scheduler), plugin.getSLF4JLogger());

        registerCommands(
                scheduler,
                messages,
                choices,
                list,
                preview,
                rewards,
                info,
                editor,
                migrations,
                migrationSources,
                flow,
                bulk,
                administration);
    }

    private Migrations buildMigrations(Path dataFolder, Clock clock) {
        Consumer<String> problems = problem -> plugin.getSLF4JLogger().warn("{}", problem);
        Path plugins = dataFolder.getParent();
        return new Migrations(
                dataFolder,
                plugins == null ? dataFolder : plugins,
                new DraftWriter(dataFolder.resolve("crates"), dataFolder.resolve("keys"), problems),
                clock,
                problems);
    }

    private EditorHome buildEditor(
            Path dataFolder,
            MenuBindings bindings,
            Windows openWindows,
            Messages messages,
            CrateCatalog crates,
            com.uxplima.crates.application.port.KeyCatalog keys,
            Scheduler scheduler) {
        AnvilInput anvilInput = new AnvilInput(plugin);
        anvilInput.install();
        this.anvil = anvilInput;
        CatalogueWords words = new CatalogueWords(messages, styler());
        TextInputInstaller.Installed input = TextInputInstaller.install(
                plugin,
                dataFolder,
                anvilInput,
                words,
                scheduler,
                Log.of(plugin.getLogger()),
                BedrockDetector.forServer(plugin.getServer()),
                BedrockScreen.forServer(plugin.getServer()));
        this.uninstallTextInput = input.uninstall();
        CrateWriter writer = new CrateWriter(
                dataFolder.resolve("crates"),
                getClass().getClassLoader(),
                problem -> plugin.getSLF4JLogger().warn("{}", problem));
        Menus engine = Objects.requireNonNull(menus, "menus");
        RewardProperties rewardProperties = new RewardProperties(
                crates,
                writer,
                engine,
                input.textInput()::prompt,
                scheduler,
                EditorLayouts.rewardEditor(dataFolder),
                EditorLayouts.listSubMenu(dataFolder),
                messages,
                styler(),
                words,
                contentChanged(scheduler));
        RewardList rewardList = new RewardList(
                engine,
                messages,
                styler(),
                crates,
                writer,
                dataFolder,
                contentChanged(scheduler),
                scheduler,
                rewardProperties);
        KeyEditor keyEditor = new KeyEditor(
                bindings,
                openWindows,
                engine,
                messages,
                styler(),
                keys,
                new KeyWriter(
                        dataFolder.resolve("keys"),
                        getClass().getClassLoader(),
                        problem -> plugin.getSLF4JLogger().warn("{}", problem)),
                input.textInput()::prompt,
                words,
                dataFolder,
                contentChanged(scheduler),
                scheduler);
        CrateEditor crateEditor = new CrateEditor(
                bindings,
                openWindows,
                engine,
                messages,
                styler(),
                crates,
                writer,
                rewardList,
                input.textInput()::prompt,
                words,
                dataFolder,
                contentChanged(scheduler),
                scheduler);
        Objects.requireNonNull(crateEditor, "crateEditor");
        Objects.requireNonNull(keyEditor, "keyEditor");
        return new EditorHome(
                bindings,
                openWindows,
                messages,
                styler(),
                () -> crates.all().size(),
                () -> keys.all().size(),
                scheduler);
    }

    private MenuBindings buildMenus(Path dataFolder, Scheduler scheduler, Messages messages) {
        MenuBindings bindings = new MenuBindings();
        CatalogueWords words = new CatalogueWords(messages, styler());
        MenuRenderer renderer = new MenuRenderer(
                new ItemRenderer(words, () -> styler().theme(), bindings.placeholders(), GapIcon.chain()),
                bindings.conditions());
        EditorRenderer editorRenderer = new EditorRenderer(words, () -> styler().theme());
        Menus engine = Menus.builder(renderer, scheduler, bindings.lists())
                .editorRenderer(editorRenderer)
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .build();
        this.menus = engine;
        MenuBasics.register(bindings, engine);
        MenuPlaceholders.registerPaging(bindings.placeholders());
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        renderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;
        this.windows = new Windows(engine, messages, dataFolder, Log.of(plugin.getLogger()));
        return bindings;
    }

    private void startRetention(Scheduler scheduler, OpeningLog log, KeyLedger ledger, Clock clock) {
        PluginSettings.Retention rules = settings.current().retention();
        if (rules.logDays() == 0 && rules.ledgerDays() == 0) {
            return;
        }
        Duration every = Duration.ofHours(Math.max(1, settings.current().purge().everyHours()));
        Runnable pass = () -> {
            try {
                long now = clock.millis();
                int dropped = rules.logDays() == 0
                        ? 0
                        : log.pruneBefore(now - Duration.ofDays(rules.logDays()).toMillis());
                dropped += rules.ledgerDays() == 0
                        ? 0
                        : ledger.pruneLedgerBefore(
                                now - Duration.ofDays(rules.ledgerDays()).toMillis());
                if (dropped > 0) {
                    plugin.getSLF4JLogger().info("Dropped {} rows past the retention window.", dropped);
                }
            } catch (RuntimeException failed) {
                plugin.getSLF4JLogger().warn("A retention pass did not finish", failed);
            }
        };
        scheduler.async(pass);
        this.retentionTask = scheduler.asyncTimer(every, every, handle -> pass.run());
    }

    private void startPurge(PurgeQuietPlayers purge, Scheduler scheduler) {
        PluginSettings.Purge rules = settings.current().purge();
        if (!rules.enabled()) {
            return;
        }
        Duration after = Duration.ofDays(rules.afterDays());
        Runnable pass = () -> {
            try {
                PurgeQuietPlayers.Swept swept = purge.sweep(after);
                if (swept.players() > 0) {
                    plugin.getSLF4JLogger()
                            .info(
                                    "Forgot {} players who had not been seen for {} days, {} rows.",
                                    swept.players(),
                                    rules.afterDays(),
                                    swept.rows());
                }
            } catch (RuntimeException failed) {
                plugin.getSLF4JLogger().warn("A purge pass did not finish", failed);
            }
        };
        if (rules.onStart()) {
            scheduler.async(pass);
        }
        if (rules.everyHours() > 0) {
            this.purgeTask = scheduler.asyncTimer(
                    Duration.ofHours(rules.everyHours()), Duration.ofHours(rules.everyHours()), handle -> pass.run());
        }
    }

    private ClaimProvider claimProvider() {
        HoconConfig config = HoconConfig.load(plugin.getDataFolder().toPath().resolve("config.conf"));
        ClaimSettings source = new ClaimSettings() {

            @Override
            public java.util.List<String> keys(String path) {
                return config.keys(path);
            }

            @Override
            public boolean getBoolean(String path, boolean fallback) {
                return config.getBoolean(path, fallback);
            }

            @Override
            public String getString(String path, String fallback) {
                return config.getString(path, fallback);
            }
        };
        Log log = Log.of(plugin.getLogger());
        return ClaimProviders.detectAll(ClaimProvidersConfig.from(source, log), plugin, plugin.getServer(), log);
    }

    private List<CurrencyBackend> currencyBackends(Consumer<String> problems) {
        return ServerCurrencies.of(
                settings.current().economy(), plugin.getName(), System.getLogger(plugin.getName()), problems);
    }

    private Database openDatabase() {
        StorageSettings storage = settings.current().storage();
        Database opened = storage.open(plugin.getDataFolder().toPath(), plugin.getName());
        this.storageOpened = storage;
        Consumer<Database> migrate =
                into -> SchemaMigrations.apply(into, storage, getClass().getClassLoader());
        StorageCopy.atStart(storage, plugin.getDataFolder().toPath(), migrate, opened);
        return opened;
    }

    private String nameOf(java.util.UUID player) {
        String name = plugin.getServer().getOfflinePlayer(player).getName();
        return name == null ? player.toString() : name;
    }

    private static String wordFor(
            Messages messages, Keys key, org.bukkit.@Nullable OfflinePlayer viewer, Map<String, String> values) {
        org.bukkit.entity.@Nullable Player online = viewer == null ? null : viewer.getPlayer();
        net.kyori.adventure.audience.Audience reader =
                online == null ? net.kyori.adventure.audience.Audience.empty() : online;
        net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[] filled = values.entrySet().stream()
                .map(entry -> com.uxplima.uxmlib.text.Text.placeholder(entry.getKey(), entry.getValue()))
                .toArray(net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[]::new);
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(messages.render(reader, key, filled));
    }

    private @Nullable BoardAnswers boardWords(Messages messages) {
        Leaderboard board = leaderboard;
        Standings held = standings;
        if (board == null || held == null) {
            return null;
        }
        CratesBoardText text = new CratesBoardText((key, reader, values) -> wordFor(
                messages, key, reader == null ? null : plugin.getServer().getOfflinePlayer(reader), values));
        return new BoardAnswers(board, held, text, () -> settings.board().emptyHead());
    }

    private void registerPlaceholders(
            Clock clock,
            PlayerTotals totals,
            LastWinners winners,
            ReadOdds odds,
            ReadMilestones milestones,
            CrateCatalog crates,
            Messages messages) {
        this.unpublish = PlaceholderExpansions.registered(
                        CratesPlaceholders.IDENTIFIER,
                        new PlaceholderRegistry()
                                .fallback(new CratesPlaceholders(
                                        clock,
                                        totals,
                                        winners,
                                        odds,
                                        milestones,
                                        settings,
                                        crates,
                                        boardWords(messages))),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
    }

    private void refreshTotals(Scheduler scheduler, PlayerTotals totals) {
        List<java.util.UUID> online = new java.util.ArrayList<>();
        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            online.add(player.getUniqueId());
        }
        scheduler.async(() -> {
            for (java.util.UUID player : online) {
                totals.refresh(player);
            }
        });
    }

    private Runnable contentChanged(Scheduler scheduler) {
        return () -> {
            readContent();
            scheduler.global(this::redrawDecorations);
        };
    }

    private void redrawDecorations() {
        if (holograms != null) {
            holograms.draw();
        }
        if (idleEffects != null) {
            idleEffects.draw();
        }
    }

    private void readContent() {
        if (contentRefusals != null) {
            contentRefusals.set(0);
        }
        if (rewardFiles != null) {
            rewardFiles.reload();
        }
        if (crateFiles != null) {
            crateFiles.reload();
        }
        if (keyFiles != null) {
            keyFiles.reload();
        }
        if (animationFiles != null) {
            animationFiles.reload();
        }
        if (keyRecipes != null) {
            keyRecipes.reload();
        }
        if (envoys != null) {
            envoys.reload();
        }
    }

    private void readWindows() {
        Windows open = windows;
        if (open == null) {
            return;
        }
        open.read(CrateWindows.MENU, CrateWindows.ROWS);
        open.read(PreviewWindow.MENU, PreviewWindow.ROWS);
        open.read(RewardWindows.KEYS_MENU, RewardWindows.ROWS);
        open.read(RewardWindows.PENDING_MENU, RewardWindows.ROWS);
        open.read(RewardWindows.BULK_MENU, RewardWindows.ROWS);
        open.read(InfoWindows.COST_MENU, InfoWindows.ROWS);
        open.read(RerollWindow.MENU, RerollWindow.ROWS);
        open.read(InfoWindows.MILESTONES_MENU, InfoWindows.ROWS);
        open.read(InfoWindows.LOG_MENU, InfoWindows.ROWS);
        open.read(CrateEditor.MENU, CrateEditor.ROWS);
        open.read(EditorHome.MENU, EditorHome.ROWS);
        open.read(KeyEditor.MENU, KeyEditor.ROWS);
    }

    void shutdown() {
        ItemConfig.forgetItemSource();
        Operands.forgetEverything();
        stopWhatRuns();
        writeWhatIsHeld();
        takeTheWindowsDown();
        takeThePlaceholdersDown();
        Guis.uninstall();
        if (database != null) {
            database.close();
            database = null;
        }
    }

    private void stopWhatRuns() {
        if (envoyTimer != null) {
            envoyTimer.stop();
            envoyTimer = null;
        }
        if (envoyRuns != null) {
            envoyRuns.stopAll();
            envoyRuns = null;
        }
        if (keyRecipes != null) {
            keyRecipes.unregisterAll();
            keyRecipes = null;
        }
        if (retentionTask != null) {
            retentionTask.cancel();
            retentionTask = null;
        }
        if (boardTask != null) {
            boardTask.cancel();
            boardTask = null;
        }
        if (purgeTask != null) {
            purgeTask.cancel();
            purgeTask = null;
        }
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
    }

    private void writeWhatIsHeld() {
        saveChoices();
        store = null;
        if (totalsTask != null) {
            totalsTask.cancel();
            totalsTask = null;
        }
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    private void takeTheWindowsDown() {
        if (uninstallTextInput != null) {
            uninstallTextInput.run();
            uninstallTextInput = null;
        }
        if (anvil != null) {
            anvil.uninstall();
            anvil = null;
        }
        if (idleEffects != null) {
            idleEffects.removeAll();
            idleEffects = null;
        }
        if (holograms != null) {
            holograms.removeAll();
            holograms = null;
        }
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
        if (menus != null) {
            menus.shutdown();
            menus = null;
        }
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private void registerCommands(
            Scheduler scheduler,
            Messages messages,
            LanguageChoices choices,
            CrateWindows list,
            PreviewWindow preview,
            RewardWindows rewards,
            InfoWindows info,
            @Nullable EditorHome editor,
            MigrationPresenter migrations,
            Migrations migrationSources,
            CrateFlow flow,
            BulkOpen bulk,
            CrateAdministration administration) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices))
                .suggestions(
                        CrateSuggestions.KEY, new CrateSuggestions(Objects.requireNonNull(crateFiles, "crateFiles")))
                .suggestions(KeySuggestions.KEY, new KeySuggestions(Objects.requireNonNull(keyFiles, "keyFiles")))
                .suggestions(MigrationSuggestions.KEY, new MigrationSuggestions(migrationSources))
                .suggestions(EnvoySuggestions.KEY, new EnvoySuggestions(Objects.requireNonNull(envoys, "envoys")));

        if (commands.isEnabled(CratesCommand.KEY, "crates")) {
            AnnotatedCommands.register(
                    plugin,
                    new CratesCommand(list, preview, rewards, info, flow, bulk, settings, administration, scheduler),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmcrates")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            messages,
                            choices,
                            administration,
                            info,
                            editor,
                            migrations,
                            flow,
                            plugin.getServer(),
                            plugin.getPluginMeta().getVersion(),
                            this::healthChecks,
                            scheduler),
                    resolvers,
                    scheduler);
        }
    }

    private List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        Windows drawn = this.windows;
        Database opened = this.database;
        com.uxplima.uxmlib.storage.sql.StorageSettings openedWith = this.storageOpened;
        CrateFiles files = this.crateFiles;
        AtomicInteger refusals = this.contentRefusals;
        ClaimProvider claims = this.claimSeam;
        CratesWallet wallet = this.crateWallet;
        return List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.ping(),
                        () -> opened == null || openedWith == null ? "not open" : openedWith.describe(opened)),
                PluginHealth.content(
                        () -> files == null ? 0 : files.all().size(), () -> refusals == null ? 0 : refusals.get()),
                PluginHealth.currencies(
                        () -> wallet == null ? List.of() : wallet.answering(),
                        () -> wallet == null ? List.of() : wallet.absent()),
                PluginHealth.claims(() -> claims != null && claims.active()),
                PluginHealth.windows(() -> drawn == null ? 0 : drawn.specs().size()),
                PluginHealth.placeholders(() -> unpublish != null));
    }

    private void useContentLines() {
        ContentLines.use(languages.entries(), settings.current().defaultLocale());
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        this.languages = readLanguages();
        reportLanguageProblems();
        useContentLines();
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
        if (crateWallet != null) {
            crateWallet.use(currencyBackends(problem -> plugin.getSLF4JLogger().warn("{}", problem)));
        }
        readContent();
        readWindows();
        redrawDecorations();
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void splitFeatureFiles(Path dataFolder) {
        try {
            List<String> moved = FeatureFiles.moveOut(dataFolder.resolve("config.conf"), PluginSettings.FEATURE_FILES);
            if (!moved.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info("Moved these settings out of config.conf into their own files: {}.", moved);
            }
            for (String block : PluginSettings.FEATURE_FILES) {
                saveIfAbsent(dataFolder, FeatureFiles.file(block));
            }
            List<String> added = PluginSettings.bringFeatureFilesUpToDate(
                    dataFolder, getClass().getClassLoader());
            if (!added.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info(
                                "{} have the keys this release adds. Nothing you wrote changed, and each file as it"
                                        + " was is in backups/.",
                                added);
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger()
                    .warn("The feature files could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        splitFeatureFiles(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveSharedTheme(dataFolder);
        for (String examples : EXAMPLE_FOLDERS) {
            if (Files.isDirectory(dataFolder.resolve(examples))) {
                continue;
            }
            for (String file : ClasspathFiles.list(getClass().getClassLoader(), examples)) {
                saveIfAbsent(dataFolder, examples + "/" + file);
            }
        }
        for (String window : ClasspathFiles.list(getClass().getClassLoader(), MENUS)) {
            saveIfAbsent(dataFolder, MENUS + "/" + window);
        }
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
