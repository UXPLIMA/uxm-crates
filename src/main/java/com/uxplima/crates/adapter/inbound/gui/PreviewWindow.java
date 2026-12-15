package com.uxplima.crates.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.ReadOdds;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.reward.Rarity;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.ListSpec;
import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class PreviewWindow {

    public static final String MENU = "preview";

    public static final int ROWS = 6;

    private static final String SOURCE_REWARDS = "crates:rewards";
    private static final String PLACEHOLDER_NAME = "reward_name";
    private static final String PLACEHOLDER_ICON = "reward_icon";
    private static final String PLACEHOLDER_TILE = "tile_reward";
    private static final String PLACEHOLDER_GLOW = "reward_glow";
    private static final String PLACEHOLDER_CRATE = "crate";

    private static final String PLACEHOLDER_GAP_MATERIAL = "gap-material";

    private static final String DEFAULT_GAP_MATERIAL = "GRAY_STAINED_GLASS_PANE";
    private static final String BLANK = " ";
    private static final String NOTHING = "";

    public sealed interface Tile {

        record OfReward(ReadOdds.Line line) implements Tile {

            public OfReward {
                Objects.requireNonNull(line, "line");
            }
        }

        record Blank() implements Tile {}
    }

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final ReadOdds odds;
    private final PluginSettings settings;
    private final Scheduler scheduler;
    private final Logger logger;

    private final ConcurrentHashMap<UUID, AtomicLong> lastOpened = new ConcurrentHashMap<>();

    public PreviewWindow(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            ReadOdds odds,
            PluginSettings settings,
            Scheduler scheduler,
            Logger logger) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.odds = Objects.requireNonNull(odds, "odds");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_REWARDS, this::tiles);
        bindings.placeholder(PLACEHOLDER_NAME, this::name);
        bindings.placeholder(PLACEHOLDER_ICON, PreviewWindow::icon);
        bindings.placeholder(
                PLACEHOLDER_GLOW,
                context -> String.valueOf(lineOf(context)
                        .map(line -> line.reward().display().rarity().isPresent())
                        .orElse(false)));
        bindings.placeholder(PLACEHOLDER_TILE, this::tile);
        bindings.placeholder(PLACEHOLDER_CRATE, this::crateName);
    }

    private List<Tile> tiles(MenuContext context) {
        return pagedByGroup(preview(context).groups(), pageSize());
    }

    static List<Tile> pagedByGroup(List<ReadOdds.GroupOdds> groups, int pageSize) {
        Objects.requireNonNull(groups, "groups");
        List<Tile> tiles = new ArrayList<>();
        for (int index = 0; index < groups.size(); index++) {
            List<ReadOdds.Line> ordered = new ArrayList<>(groups.get(index).lines());
            ordered.sort(java.util.Comparator.comparingInt(
                            (ReadOdds.Line line) -> line.reward().display().order())
                    .thenComparing(line -> line.reward().id().value()));
            for (ReadOdds.Line line : ordered) {
                tiles.add(new Tile.OfReward(line));
            }
            if (index < groups.size() - 1) {
                padToTheEndOfThePage(tiles, pageSize);
            }
        }
        return List.copyOf(tiles);
    }

    private static void padToTheEndOfThePage(List<Tile> tiles, int pageSize) {
        if (pageSize <= 0) {
            return;
        }
        while (tiles.size() % pageSize != 0) {
            tiles.add(new Tile.Blank());
        }
    }

    private int pageSize() {
        return windows.spec(MENU).map(PreviewWindow::rewardSlots).orElse(0);
    }

    private static int rewardSlots(MenuSpec spec) {
        for (MenuItemSpec item : spec.items().values()) {
            java.util.Optional<ListSpec> list = item.list();
            if (list.isPresent() && SOURCE_REWARDS.equals(list.get().source().id())) {
                return item.slots().slots().size();
            }
        }
        return 0;
    }

    public ReadOdds odds() {
        return odds;
    }

    public void open(Player player, CrateId crate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        if (tooSoon(player)) {
            messages.send(player, Keys.PREVIEW_TOO_FAST);
            return;
        }
        scheduler.async(() -> {
            java.util.Optional<ReadOdds.Preview> snapshot;
            try {
                snapshot = odds.of(player.getUniqueId(), crate);
            } catch (RuntimeException unreadable) {
                logger.warn("Cannot read the preview of {}", crate, unreadable);
                scheduler.entity(player, () -> messages.send(player, Keys.MENU_UNAVAILABLE));
                return;
            }
            if (snapshot.isEmpty()) {
                scheduler.entity(
                        player,
                        () -> messages.send(player, Keys.CRATE_UNKNOWN, Text.placeholder("crate", crate.value())));
                return;
            }
            scheduler.entity(player, () -> windows.open(player, MENU, snapshot.get()));
        });
    }

    private boolean tooSoon(Player player) {
        long cooldown = settings.current().opening().previewCooldownMillis();
        if (cooldown <= 0) {
            return false;
        }
        long now = System.currentTimeMillis();
        AtomicLong last = lastOpened.computeIfAbsent(player.getUniqueId(), id -> new AtomicLong(0));
        long previous = last.get();
        if (now - previous < cooldown) {
            return true;
        }
        last.set(now);
        return false;
    }

    public void forget(UUID player) {
        lastOpened.remove(player);
    }

    private String name(MenuContext context) {
        return lineOf(context)
                .map(line -> Tooltips.line(
                        Texts.of(styler, line.reward().display().name(), messages.localeOf(context.viewer()))))
                .orElse(BLANK);
    }

    private String crateName(MenuContext context) {
        return Tooltips.line(Texts.of(styler, preview(context).crate().name(), messages.localeOf(context.viewer())));
    }

    private static String icon(MenuContext context) {
        java.util.Optional<ReadOdds.Line> found = lineOf(context);
        if (found.isEmpty()) {
            return GapIcon.of(context.localPlaceholders().getOrDefault(PLACEHOLDER_GAP_MATERIAL, DEFAULT_GAP_MATERIAL));
        }
        ReadOdds.Line line = found.get();
        if (line.reward().display().icon().isPresent()) {
            return line.reward().display().icon().get().material();
        }
        List<com.uxplima.crates.domain.ItemSpec> items = line.reward().grant().items();
        return items.isEmpty()
                ? context.localPlaceholders().getOrDefault("icon-command", "PAPER")
                : items.get(0).material();
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        java.util.Optional<ReadOdds.Line> found = lineOf(context);
        if (found.isEmpty()) {
            return NOTHING;
        }
        ReadOdds.Line line = found.get();
        Locale locale = messages.localeOf(viewer);
        PluginSettings.OddsDisplay display = settings.current().odds();
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_REWARD_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, Keys.MENU_REWARD_DESCRIPTION))
                .lines(Texts.of(styler, line.reward().display().lore(), locale))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS));
        lore = withOdds(lore, viewer, line, display);
        java.util.Optional<Rarity> rarity = line.reward().display().rarity();
        if (rarity.isPresent()) {
            lore = lore.row(messages.render(viewer, Keys.MENU_REWARD_RARITY_LABEL), rarityName(rarity.get(), locale));
        }
        lore = lore.row(
                messages.render(viewer, Keys.MENU_REWARD_GROUP_LABEL),
                Texts.of(styler, line.group().name(), locale));
        if (!line.odds().winnable()) {
            lore = lore.status(
                    messages.render(viewer, Keys.MENU_REWARD_STATE_LABEL),
                    messages.render(
                            viewer, line.exhausted() ? Keys.MENU_REWARD_EXHAUSTED : Keys.MENU_REWARD_UNWINNABLE));
        }
        return Tooltips.of(
                styler.theme(), Texts.of(styler, line.reward().display().name(), locale), lore.build(), context);
    }

    private Lore withOdds(Lore lore, Player viewer, ReadOdds.Line line, PluginSettings.OddsDisplay display) {
        if (!display.shown()) {
            return lore.row(
                    messages.render(viewer, Keys.MENU_REWARD_CHANCE_LABEL),
                    messages.render(viewer, Keys.MENU_REWARD_ODDS_HIDDEN));
        }
        return lore.row(
                        messages.render(viewer, Keys.MENU_REWARD_WEIGHT_LABEL),
                        Text.mini(number(line.odds().weight(), 0)))
                .row(messages.render(viewer, Keys.MENU_REWARD_CHANCE_LABEL), chance(viewer, line, display));
    }

    private Component chance(Player viewer, ReadOdds.Line line, PluginSettings.OddsDisplay display) {
        return messages.render(
                viewer,
                Keys.MENU_REWARD_CHANCE_VALUE,
                Text.placeholder("chance", number(line.odds().chance() * 100, display.decimals())));
    }

    private Component rarityName(Rarity rarity, Locale locale) {
        return Texts.of(styler, rarity.name(), locale);
    }

    private static String number(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + Math.max(0, decimals) + "f", value);
    }

    private static java.util.Optional<ReadOdds.Line> lineOf(MenuContext context) {
        return context.entry(Tile.class) instanceof Tile.OfReward reward
                ? java.util.Optional.of(reward.line())
                : java.util.Optional.empty();
    }

    private static ReadOdds.Preview preview(MenuContext context) {
        return context.subject(ReadOdds.Preview.class);
    }
}
