package com.uxplima.crates.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.crate.BroadcastRule;
import com.uxplima.crates.domain.crate.BulkRule;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.CrateDecoration;
import com.uxplima.crates.domain.crate.CrateEffects;
import com.uxplima.crates.domain.crate.CrateShape;
import com.uxplima.crates.domain.crate.HologramStyle;
import com.uxplima.crates.domain.crate.OpenCooldown;
import com.uxplima.crates.domain.crate.Selection;
import com.uxplima.crates.domain.crate.Visibility;
import com.uxplima.crates.domain.crate.WorldFilter;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.key.KeyKind;
import com.uxplima.crates.domain.key.KeyRequirement;
import com.uxplima.crates.domain.reward.Rarity;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class CrateFiles implements CrateCatalog {

    private static final String SUFFIX = ".conf";
    private static final String POSITIONS = "shape.positions";

    private final Path folder;
    private final Consumer<String> problems;
    private final CurrencyCheck currencies;

    private final SharedRewards shared;

    private final boolean ownsShared;

    private volatile Map<CrateId, Crate> crates = Map.of();

    public CrateFiles(Path folder, Consumer<String> problems, CurrencyCheck currencies) {
        this(folder, problems, currencies, new SharedRewards(siblingRewards(folder), problems), true);
    }

    public CrateFiles(Path folder, Consumer<String> problems, CurrencyCheck currencies, SharedRewards shared) {
        this(folder, problems, currencies, shared, false);
    }

    private CrateFiles(
            Path folder, Consumer<String> problems, CurrencyCheck currencies, SharedRewards shared, boolean owned) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.problems = Objects.requireNonNull(problems, "problems");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.shared = Objects.requireNonNull(shared, "shared");
        this.ownsShared = owned;
    }

    private static Path siblingRewards(Path crates) {
        Path parent = Objects.requireNonNull(crates, "folder").getParent();
        return parent == null ? Path.of("rewards") : parent.resolve("rewards");
    }

    public void reload() {
        if (ownsShared) {
            shared.reload();
        }
        Map<CrateId, Crate> found = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) {
            crates = Map.of();
            return;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(SUFFIX))
                    .sorted()
                    .toList()) {
                readOne(file).ifPresent(crate -> found.put(crate.id(), crate));
            }
        } catch (IOException unreadable) {
            problems.accept("the crates folder at " + folder + " could not be listed: " + unreadable.getMessage());
        }
        crates = Collections.unmodifiableMap(found);
    }

    @Override
    public Optional<Crate> find(CrateId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(crates.get(id));
    }

    @Override
    public List<Crate> all() {
        return List.copyOf(crates.values());
    }

    @Override
    public Optional<Crate> at(WorldPosition position) {
        Objects.requireNonNull(position, "position");
        for (Crate crate : crates.values()) {
            if (crate.positions().contains(position)) {
                return Optional.of(crate);
            }
        }
        return Optional.empty();
    }

    @Override
    public void addPosition(CrateId id, WorldPosition position) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(position, "position");
        edit(id, written -> {
            if (!written.contains(position.written())) {
                written.add(position.written());
            }
        });
        reload();
    }

    @Override
    public Optional<CrateId> removePosition(WorldPosition position) {
        Objects.requireNonNull(position, "position");
        Optional<Crate> holder = at(position);
        if (holder.isEmpty()) {
            return Optional.empty();
        }
        CrateId id = holder.get().id();
        edit(id, written -> written.remove(position.written()));
        reload();
        return Optional.of(id);
    }

    private void edit(CrateId id, Consumer<List<String>> change) {
        Path file = folder.resolve(id.value() + SUFFIX);
        HoconConfigurationLoader loader =
                HoconConfigurationLoader.builder().path(file).build();
        try {
            ConfigurationNode root = loader.load();
            ConfigurationNode node = root.node((Object[]) POSITIONS.split("\\.", -1));
            List<String> written = new ArrayList<>(RewardFiles.strings(node));
            change.accept(written);
            node.setList(String.class, written);
            loader.save(root);
        } catch (org.spongepowered.configurate.ConfigurateException unwritable) {
            problems.accept("the crate file " + file + " could not be written: " + unwritable.getMessage());
        }
    }

    private static BulkRule bulkOf(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return BulkRule.serverDefault();
        }
        int cap = node.node("cap").getInt(0);
        return new BulkRule(
                cap > 0 ? java.util.OptionalInt.of(cap) : java.util.OptionalInt.empty(),
                announceOf(node.node("announce").getString("")));
    }

    private static BulkRule.Announce announceOf(String written) {
        try {
            return BulkRule.Announce.valueOf(written.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return BulkRule.serverDefault().announce();
        }
    }

    private static Selection selectionOf(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Selection.rolled();
        }
        return new Selection(
                node.node("enabled").getBoolean(false),
                node.node("picks").getInt(Selection.DEFAULT_PICKS),
                node.node("faces").getInt(Selection.DEFAULT_FACES),
                node.node("face-down").getBoolean(false));
    }

    private Optional<Crate> readOne(Path file) {
        String name = file.getFileName().toString();
        String id = name.substring(0, name.length() - SUFFIX.length());
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            List<String> cost = RewardFiles.strings(root.node("cost"));
            List<String> requirements = RewardFiles.strings(root.node("requirements"));
            if (unchargeable(file, cost, requirements)) {
                return Optional.empty();
            }
            Map<String, Rarity> rarities = RewardFiles.rarities(root);
            return Optional.of(new Crate(
                    new CrateId(id),
                    ContentText.read(root.node("name"), id),
                    keyOf(root.node("key")),
                    cost,
                    requirements,
                    RewardFiles.optionalString(root.node("permission")),
                    shapeOf(root.node("shape"), file),
                    visibilityOf(root.node("visibility")),
                    root.node("animation").getString("reel"),
                    new OpenCooldown(root.node("cooldown").getLong(0)),
                    broadcastOf(root.node("broadcast")),
                    worldsOf(root.node("worlds")),
                    decorationOf(root),
                    RewardFiles.read(root, rarities, shared, line -> problems.accept(name + ": " + line)),
                    root.node("no-repeat").getBoolean(false),
                    selectionOf(root.node("selection")),
                    bulkOf(root.node("bulk")),
                    new CrateEffects(
                            RewardFiles.strings(root.node("effects", "open")),
                            RewardFiles.strings(root.node("effects", "win")))));
        } catch (RuntimeException | org.spongepowered.configurate.ConfigurateException unreadable) {
            problems.accept("the crate file " + file + " could not be read: " + unreadable.getMessage());
            return Optional.empty();
        }
    }

    private boolean unchargeable(Path file, List<String> cost, List<String> requirements) {
        boolean wrong = false;
        for (String line : cost) {
            Optional<String> problem = currencies.problemInCost(line);
            if (problem.isPresent()) {
                problems.accept("the crate file " + file + " is not loaded: its cost " + problem.get());
                wrong = true;
            }
        }
        for (String line : requirements) {
            Optional<String> problem = currencies.problemInRequirement(line);
            if (problem.isPresent()) {
                problems.accept("the crate file " + file + " is not loaded: its requirements " + problem.get());
                wrong = true;
            }
        }
        return wrong;
    }

    private static KeyRequirement keyOf(ConfigurationNode node) {
        if (node.virtual() || node.node("amount").getInt(1) <= 0) {
            return KeyRequirement.none();
        }
        return new KeyRequirement(
                new KeyId(node.node("id").getString("common-key")),
                node.node("amount").getInt(1),
                kindOf(node.node("kind").getString("either")));
    }

    private static KeyKind kindOf(String written) {
        return switch (written.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "physical" -> KeyKind.PHYSICAL;
            case "virtual" -> KeyKind.VIRTUAL;
            default -> KeyKind.EITHER;
        };
    }

    private CrateShape shapeOf(ConfigurationNode node, Path file) {
        if (!"block".equalsIgnoreCase(node.node("type").getString("menu"))) {
            return new CrateShape.Menu();
        }
        List<WorldPosition> positions = new ArrayList<>();
        for (String written : RewardFiles.strings(node.node("positions"))) {
            try {
                positions.add(WorldPosition.parse(written));
            } catch (IllegalArgumentException unreadable) {
                problems.accept(file + " holds an unreadable position: " + unreadable.getMessage());
            }
        }
        return new CrateShape.Block(node.node("material").getString("CHEST"), positions);
    }

    private static Visibility visibilityOf(ConfigurationNode node) {
        String mode = node.node("mode").getString("opener").trim().toLowerCase(java.util.Locale.ROOT);
        return switch (mode) {
            case "everyone" -> new Visibility.Everyone();
            case "radius" ->
                new Visibility.WithinRadius(Math.max(1, node.node("radius").getInt(16)));
            default -> new Visibility.OpenerOnly();
        };
    }

    private static WorldFilter worldsOf(ConfigurationNode node) {
        List<String> named = new ArrayList<>();
        for (ConfigurationNode child : node.node("list").childrenList()) {
            String world = child.getString("");
            if (world != null && !world.isBlank()) {
                named.add(world.strip());
            }
        }
        String mode = node.node("mode").getString("blacklist");
        return new WorldFilter(
                "whitelist".equalsIgnoreCase(mode) ? WorldFilter.Mode.WHITELIST : WorldFilter.Mode.BLACKLIST, named);
    }

    private static BroadcastRule broadcastOf(ConfigurationNode node) {
        if (!node.node("enabled").getBoolean(false)) {
            return BroadcastRule.silent();
        }
        return new BroadcastRule(true, node.node("threshold").getInt(0));
    }

    private static CrateDecoration decorationOf(ConfigurationNode root) {
        ConfigurationNode hologram = root.node("hologram");
        return new CrateDecoration(
                ContentText.readLines(linesOf(hologram)),
                RewardFiles.optionalString(root.node("idle-effect")),
                styleOf(hologram));
    }

    private static ConfigurationNode linesOf(ConfigurationNode hologram) {
        return hologram.node("lines").virtual() ? hologram : hologram.node("lines");
    }

    private static HologramStyle styleOf(ConfigurationNode hologram) {
        if (hologram.virtual() || hologram.node("lines").virtual()) {
            return HologramStyle.plain();
        }
        return new HologramStyle(
                hologram.node("height").getDouble(HologramStyle.DEFAULT_HEIGHT),
                hologram.node("view-distance").getDouble(HologramStyle.DEFAULT_VIEW_DISTANCE),
                hologram.node("refresh-millis").getInt(HologramStyle.DEFAULT_REFRESH_MILLIS),
                ItemSpecs.write(hologram.node("appearance")));
    }
}
