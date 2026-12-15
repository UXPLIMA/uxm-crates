package com.uxplima.crates.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.milestone.Milestone;
import com.uxplima.crates.domain.milestone.MilestoneScope;
import com.uxplima.crates.domain.reroll.RerollGroup;
import com.uxplima.crates.domain.reroll.RerollLadder;
import com.uxplima.crates.domain.reroll.RerollPrice;
import com.uxplima.uxmlib.board.BoardSettings;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    public static final List<String> FEATURE_FILES = List.of("opening", "economy");

    public static List<String> bringFeatureFilesUpToDate(Path folder, ClassLoader resources) {
        return FeatureFiles.bringUpToDate(folder, FEATURE_FILES, resources, OPERATOR_LISTS);
    }

    private static final String[] OPERATOR_LISTS = {
        "claims.providers",
        "economy.placeholder",
        "economy.bridges",
        "rerolls.groups",
        "milestones.per-crate",
        "milestones.every-crate",
        "luck.permission"
    };

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources, OPERATOR_LISTS);
    }

    public record Opening(
            String defaultVisibility,
            int defaultRadius,
            long skipAfterMillis,
            boolean skippable,
            int bulkCap,
            long previewCooldownMillis,
            String windowFill,
            String windowPointer) {

        public Opening {
            Objects.requireNonNull(defaultVisibility, "defaultVisibility");
            Objects.requireNonNull(windowFill, "windowFill");
            Objects.requireNonNull(windowPointer, "windowPointer");
        }
    }

    public record OddsDisplay(boolean shown, int decimals) {}

    public record Idle(long lookForViewersMillis, double viewDistance) {

        public Idle {
            if (lookForViewersMillis < 1) {
                throw new IllegalArgumentException(
                        "a crate looks for a viewer at least once a millisecond, got: " + lookForViewersMillis);
            }
            if (!(viewDistance > 0)) {
                throw new IllegalArgumentException("a view distance is more than nothing, got: " + viewDistance);
            }
        }
    }

    public record Pushback(double velocity, List<String> actions) {

        public Pushback {
            actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        }
    }

    public record ClaimRules(boolean placeInsideOthersClaims, boolean openInsideOthersClaims) {}

    public record Retention(int logDays, int ledgerDays) {

        public Retention {
            if (logDays < 0 || ledgerDays < 0) {
                throw new IllegalArgumentException("a retention window is never negative");
            }
        }

        public static Retention forever() {
            return new Retention(0, 0);
        }
    }

    public record Purge(boolean enabled, int afterDays, boolean onStart, int everyHours) {

        public Purge {
            if (afterDays < 1) {
                throw new IllegalArgumentException("a purge waits at least one day, got: " + afterDays);
            }
            if (everyHours < 0) {
                throw new IllegalArgumentException("a purge interval is never negative, got: " + everyHours);
            }
        }
    }

    public record LuckLadder(Map<String, Double> multipliers) {

        public LuckLadder {
            multipliers = Map.copyOf(multipliers);
            for (Map.Entry<String, Double> entry : multipliers.entrySet()) {
                double value = entry.getValue();
                if (!Double.isFinite(value) || value <= 0) {
                    throw new IllegalArgumentException(
                            "a luck multiplier is a finite number above zero, got: " + entry.getKey() + " = " + value);
                }
            }
        }

        public static LuckLadder none() {
            return new LuckLadder(Map.of());
        }

        public double of(java.util.function.Predicate<String> holds) {
            Objects.requireNonNull(holds, "holds");
            double best = 1;
            for (Map.Entry<String, Double> entry : multipliers.entrySet()) {
                if (holds.test(entry.getKey()) && entry.getValue() > best) {
                    best = entry.getValue();
                }
            }
            return best;
        }
    }

    public record LogSettings(boolean toDatabase, boolean toFile, String fileTemplate) {

        public LogSettings {
            Objects.requireNonNull(fileTemplate, "fileTemplate");
        }
    }

    public record MilestoneLadders(List<Milestone> perCrate, List<Milestone> everyCrate) {

        public MilestoneLadders {
            perCrate = List.copyOf(perCrate);
            everyCrate = List.copyOf(everyCrate);
        }

        public List<Milestone> of(MilestoneScope scope) {
            Objects.requireNonNull(scope, "scope");
            return scope.isEveryCrate() ? everyCrate : perCrate;
        }

        public boolean isEmpty() {
            return perCrate.isEmpty() && everyCrate.isEmpty();
        }
    }

    public record Snapshot(
            LanguageSettings language,
            StorageSettings storage,
            Opening opening,
            Idle idle,
            OddsDisplay odds,
            Pushback pushback,
            ClaimRules claims,
            LogSettings log,
            Purge purge,
            Retention retention,
            LuckLadder luck,
            EconomyOptions economy,
            RerollLadder rerolls,
            RerollPrice rerollPrice,
            MilestoneLadders milestones,
            ItemSpec linkTool,
            String broadcastOptOut,
            int ledgerPageSize,
            int logPageSize,
            int placeholderRefreshSeconds,
            boolean editorEnabled,
            String dateFormat) {

        public static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd HH:mm";

        public Snapshot(
                LanguageSettings language,
                StorageSettings storage,
                Opening opening,
                Idle idle,
                OddsDisplay odds,
                Pushback pushback,
                ClaimRules claims,
                LogSettings log,
                Purge purge,
                Retention retention,
                LuckLadder luck,
                EconomyOptions economy,
                RerollLadder rerolls,
                RerollPrice rerollPrice,
                MilestoneLadders milestones,
                ItemSpec linkTool,
                String broadcastOptOut,
                int ledgerPageSize,
                int logPageSize,
                int placeholderRefreshSeconds,
                boolean editorEnabled) {
            this(
                    language,
                    storage,
                    opening,
                    idle,
                    odds,
                    pushback,
                    claims,
                    log,
                    purge,
                    retention,
                    luck,
                    economy,
                    rerolls,
                    rerollPrice,
                    milestones,
                    linkTool,
                    broadcastOptOut,
                    ledgerPageSize,
                    logPageSize,
                    placeholderRefreshSeconds,
                    editorEnabled,
                    DEFAULT_DATE_FORMAT);
        }

        public Snapshot(
                LanguageSettings language,
                StorageSettings storage,
                Opening opening,
                Idle idle,
                OddsDisplay odds,
                Pushback pushback,
                ClaimRules claims,
                LogSettings log,
                Purge purge,
                LuckLadder luck,
                EconomyOptions economy,
                RerollLadder rerolls,
                RerollPrice rerollPrice,
                MilestoneLadders milestones,
                ItemSpec linkTool,
                String broadcastOptOut,
                int ledgerPageSize,
                int logPageSize,
                int placeholderRefreshSeconds) {
            this(
                    language,
                    storage,
                    opening,
                    idle,
                    odds,
                    pushback,
                    claims,
                    log,
                    purge,
                    Retention.forever(),
                    luck,
                    economy,
                    rerolls,
                    rerollPrice,
                    milestones,
                    linkTool,
                    broadcastOptOut,
                    ledgerPageSize,
                    logPageSize,
                    placeholderRefreshSeconds,
                    true);
        }

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(storage, "storage");
            Objects.requireNonNull(opening, "opening");
            Objects.requireNonNull(idle, "idle");
            Objects.requireNonNull(odds, "odds");
            Objects.requireNonNull(pushback, "pushback");
            Objects.requireNonNull(claims, "claims");
            Objects.requireNonNull(log, "log");
            Objects.requireNonNull(purge, "purge");
            Objects.requireNonNull(luck, "luck");
            Objects.requireNonNull(rerollPrice, "rerollPrice");
            Objects.requireNonNull(economy, "economy");
            Objects.requireNonNull(rerolls, "rerolls");
            Objects.requireNonNull(broadcastOptOut, "broadcastOptOut");
            Objects.requireNonNull(milestones, "milestones");
            Objects.requireNonNull(linkTool, "linkTool");
            Objects.requireNonNull(dateFormat, "dateFormat");
            formatterOf(dateFormat);
        }

        public String when(Instant at) {
            Objects.requireNonNull(at, "at");
            return formatterOf(dateFormat).format(at);
        }

        private static DateTimeFormatter formatterOf(String pattern) {
            try {
                return DateTimeFormatter.ofPattern(pattern, Locale.ROOT).withZone(ZoneId.systemDefault());
            } catch (IllegalArgumentException notAPattern) {
                throw new IllegalArgumentException(
                        "date-format is not a date pattern: " + pattern + " (" + notAPattern.getMessage() + ")",
                        notAPattern);
            }
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }
    }

    private final Path file;

    private volatile Snapshot current;

    private volatile BoardSettings board;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
        this.board = BoardSettings.read(HoconConfig.load(file), "leaderboard");
    }

    public Snapshot current() {
        return current;
    }

    public BoardSettings board() {
        return board;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        Snapshot next = read();
        BoardSettings nextBoard = BoardSettings.read(HoconConfig.load(file), "leaderboard");
        this.current = next;
        this.board = nextBoard;
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        FeatureFiles.readInto(
                config, Objects.requireNonNull(file.toAbsolutePath().getParent(), "folder"), FEATURE_FILES);
        return new Snapshot(
                language(config),
                storage(config),
                opening(config),
                idle(config),
                odds(config),
                pushback(config),
                claims(config),
                logSettings(config),
                purge(config),
                retention(config),
                luck(config),
                economy(config),
                rerolls(config),
                rerollPrice(config),
                milestones(config),
                linkTool(config),
                config.getString("broadcast.opt-out-permission", "uxmcrates.broadcast.hide"),
                Math.max(1, config.getInt("ledger.page-size", 45)),
                Math.max(1, config.getInt("log.page-size", 45)),
                Math.max(1, config.getInt("placeholders.refresh-seconds", 5)),
                config.getBoolean("editor.enabled", true),
                config.getString("date-format", Snapshot.DEFAULT_DATE_FORMAT));
    }

    private static StorageSettings storage(HoconConfig config) {
        return StorageSettings.read(config, "storage", "crates.db", "uxmcrates_");
    }

    private static Opening opening(HoconConfig config) {
        return new Opening(
                config.getString("opening.default-visibility", "opener"),
                Math.max(1, config.getInt("opening.default-radius", 16)),
                Math.max(0, config.getLong("opening.skip-after-ms", 500)),
                config.getBoolean("opening.skippable", true),
                Math.max(1, config.getInt("opening.bulk-cap", 25)),
                Math.max(0, config.getLong("opening.preview-cooldown-ms", 2500)),
                config.getString("opening.window.fill", "GRAY_STAINED_GLASS_PANE"),
                config.getString("opening.window.pointer", "LIME_STAINED_GLASS_PANE"));
    }

    private static Idle idle(HoconConfig config) {
        return new Idle(
                Math.max(1, config.getLong("idle.look-for-viewers-ms", 1000)),
                Math.max(1, config.getDouble("idle.view-distance", 24)));
    }

    private static OddsDisplay odds(HoconConfig config) {
        return new OddsDisplay(
                config.getBoolean("odds.show", true), Math.max(0, Math.min(6, config.getInt("odds.decimals", 2))));
    }

    private static Pushback pushback(HoconConfig config) {
        return new Pushback(config.getDouble("pushback.velocity", 0.4), refusal(config));
    }

    private static List<String> refusal(HoconConfig config) {
        List<String> written = config.nodeAt("pushback", "actions").virtual()
                ? SHIPPED_REFUSAL
                : List.copyOf(config.getList("pushback.actions", String.class));
        String sound = config.getString("pushback.sound", "");
        if (sound.isBlank()) {
            return written;
        }
        List<String> folded = new ArrayList<>();
        folded.add("[sound] " + sound + " 1 1");
        folded.addAll(written);
        return List.copyOf(folded);
    }

    private static final List<String> SHIPPED_REFUSAL = List.of("[sound] block.note_block.bass 1 1");

    private static ClaimRules claims(HoconConfig config) {
        return new ClaimRules(
                config.getBoolean("claims.place-inside-others-claims", false),
                config.getBoolean("claims.open-inside-others-claims", true));
    }

    private static Retention retention(HoconConfig config) {
        return new Retention(
                Math.max(0, config.getInt("retention.log-days", 0)),
                Math.max(0, config.getInt("retention.ledger-days", 0)));
    }

    private static Purge purge(HoconConfig config) {
        return new Purge(
                config.getBoolean("purge.enabled", false),
                Math.max(1, config.getInt("purge.after-days", 180)),
                config.getBoolean("purge.on-start", true),
                Math.max(0, config.getInt("purge.every-hours", 12)));
    }

    private static LuckLadder luck(HoconConfig config) {
        Map<String, Double> written = new LinkedHashMap<>();
        for (String node : config.keys("luck.permission")) {
            double value = config.getDouble("luck.permission." + node, 1);
            if (Double.isFinite(value) && value > 0) {
                written.put(node, value);
            }
        }
        return new LuckLadder(written);
    }

    private static LogSettings logSettings(HoconConfig config) {
        return new LogSettings(
                config.getBoolean("log.to-database", true),
                config.getBoolean("log.to-file", true),
                config.getString("log.file", "logs/crates-%date%.log"));
    }

    private static EconomyOptions economy(HoconConfig config) {
        return new EconomyOptions(
                Math.max(1, config.getLong("economy.treasury-wait-ms", 250)),
                placeholderCurrencies(config),
                bridges(config));
    }

    private static List<EconomyOptions.PlaceholderCurrency> placeholderCurrencies(HoconConfig config) {
        List<EconomyOptions.PlaceholderCurrency> found = new ArrayList<>();
        for (String id : config.keys("economy.placeholder")) {
            String path = "economy.placeholder." + id + ".";
            found.add(new EconomyOptions.PlaceholderCurrency(
                    id,
                    config.getString(path + "balance", ""),
                    config.getString(path + "take", ""),
                    config.getString(path + "thousands", "")));
        }
        return List.copyOf(found);
    }

    private static List<EconomyOptions.Bridge> bridges(HoconConfig config) {
        List<EconomyOptions.Bridge> found = new ArrayList<>();
        for (String id : config.keys("economy.bridges")) {
            String path = "economy.bridges." + id + ".";
            found.add(new EconomyOptions.Bridge(
                    id,
                    config.getString(path + "plugin", ""),
                    config.getString(path + "class", ""),
                    config.getString(path + "access", "service"),
                    config.getString(path + "accessor", ""),
                    config.getString(path + "balance-method", ""),
                    config.getString(path + "take-method", ""),
                    config.getString(path + "argument", "offline-player"),
                    config.getString(path + "answer", "boolean"),
                    config.getString(path + "currencies", "one"),
                    config.getString(path + "currency-class", ""),
                    config.getString(path + "currency-lookup", ""),
                    config.getBoolean(path + "take-negates", false),
                    config.getString(path + "caller", "")));
        }
        return List.copyOf(found);
    }

    private static ItemSpec linkTool(HoconConfig config) {
        return ItemSpecs.read(config.nodeAt("link-tool", "item")).orElseGet(() -> ItemSpec.of("BLAZE_ROD", 1));
    }

    private static RerollPrice rerollPrice(HoconConfig config) {
        String currency = config.getString("rerolls.price.currency", "");
        String amount = config.getString("rerolls.price.amount", "");
        return currency.isBlank() || amount.isBlank()
                ? RerollPrice.free()
                : new RerollPrice(currency, amount, Math.max(0, config.getInt("rerolls.price.maximum", 0)));
    }

    private static RerollLadder rerolls(HoconConfig config) {
        List<RerollGroup> rungs = new ArrayList<>();
        for (String id : config.keys("rerolls.groups")) {
            String path = "rerolls.groups." + id + ".";
            rungs.add(new RerollGroup(
                    id,
                    config.getString(path + "permission", "uxmcrates.reroll." + id),
                    Math.max(0, config.getInt(path + "amount", 1)),
                    ContentText.read(config.nodeAt("rerolls", "groups", id, "refusal"), ""),
                    config.getInt(path + "priority", 0)));
        }
        return RerollLadder.of(rungs);
    }

    private static MilestoneLadders milestones(HoconConfig config) {
        List<Milestone> perCrate = ladderAt(config, "milestones.per-crate");
        return new MilestoneLadders(
                perCrate.isEmpty() ? ladderAt(config, "milestones") : perCrate,
                ladderAt(config, "milestones.every-crate"));
    }

    private static List<Milestone> ladderAt(HoconConfig config, String block) {
        List<Milestone> found = new ArrayList<>();
        for (String openings : config.keys(block)) {
            String path = block + "." + openings + ".";
            int at = readOpenings(openings);
            if (at < 1) {
                continue;
            }
            found.add(new Milestone(
                    at,
                    ContentText.read(nodeAt(config, path + "name"), openings),
                    itemsAt(config, path + "items"),
                    config.getList(path + "commands", String.class),
                    config.getBoolean(path + "automatic", false)));
        }
        found.sort(java.util.Comparator.comparingInt(Milestone::openings));
        return List.copyOf(found);
    }

    private static org.spongepowered.configurate.ConfigurationNode nodeAt(HoconConfig config, String path) {
        return config.nodeAt((Object[]) path.split("\\.", -1));
    }

    private static List<ItemSpec> itemsAt(HoconConfig config, String path) {
        return ItemSpecs.readList(nodeAt(config, path));
    }

    private static int readOpenings(String key) {
        try {
            return Integer.parseInt(key.trim());
        } catch (NumberFormatException notANumber) {
            return 0;
        }
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
