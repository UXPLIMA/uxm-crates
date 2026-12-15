package com.uxplima.crates.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.outbound.CrateWriter;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.Identifiers;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.CrateShape;
import com.uxplima.crates.domain.crate.Visibility;
import com.uxplima.crates.domain.crate.WorldFilter;
import com.uxplima.uxmlib.gui.GuiText;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.EnumProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class CrateEditor {

    public static final String MENU = "editor";

    public static final int ROWS = 6;

    private static final String INPUT_KEY = "editor.text-field";

    private static final String VALUE_LINE = Keys.MENU_EDITOR_VALUE.defaultTemplate();

    private static final String SOURCE_CRATES = "crates:editor-crates";
    private static final String ACTION_PROPERTIES = "crates:editor-properties";
    private static final String ACTION_REWARDS = "crates:editor-rewards";
    private static final String ACTION_NEW = "crates:editor-new";

    private static final String ACTION_OPEN = "crates:editor-open";

    private static final String PLACEHOLDER_NAME = "editor_crate";
    private static final String PLACEHOLDER_ICON = "editor_icon";
    private static final String PLACEHOLDER_TILE = "tile_editor_crate";
    private static final String ICON_MENU = "icon-menu";
    private static final String DEFAULT_ICON = "CHEST";

    public record Row(Crate crate) {}

    public record View(List<Row> rows) {

        public View {
            rows = List.copyOf(rows);
        }
    }

    private final Windows windows;
    private final Menus menus;
    private final Messages messages;
    private final Styler styler;
    private final CrateCatalog crates;
    private final CrateWriter writer;
    private final RewardList rewards;
    private final CatalogTextPrompt prompt;
    private final GuiText guiWords;
    private final Path dataFolder;
    private final Runnable contentChanged;
    private final Scheduler scheduler;

    public CrateEditor(
            MenuBindings bindings,
            Windows windows,
            Menus menus,
            Messages messages,
            Styler styler,
            CrateCatalog crates,
            CrateWriter writer,
            RewardList rewards,
            CatalogTextPrompt prompt,
            GuiText guiWords,
            Path dataFolder,
            Runnable contentChanged,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.guiWords = Objects.requireNonNull(guiWords, "guiWords");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.contentChanged = Objects.requireNonNull(contentChanged, "contentChanged");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_CRATES, context -> context.subject(View.class).rows());
        bindings.action(ACTION_PROPERTIES, context -> openProperties(context.player(), crateOf(context)));
        bindings.action(ACTION_REWARDS, context -> {
            Player player = context.player();
            CrateId id = crateOf(context);
            this.rewards.open(player, id, () -> open(player));
        });
        bindings.action(ACTION_NEW, this::askForANewCrate);
        bindings.action(ACTION_OPEN, context -> open(context.player()));
        bindings.placeholder(PLACEHOLDER_NAME, this::name);
        bindings.placeholder(PLACEHOLDER_ICON, CrateEditor::icon);
        bindings.placeholder(PLACEHOLDER_TILE, this::tile);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.async(() -> {
            List<Row> rows = new ArrayList<>();
            for (Crate crate : crates.all()) {
                rows.add(new Row(crate));
            }
            scheduler.entity(player, () -> windows.open(player, MENU, new View(rows)));
        });
    }

    public void openProperties(Player player, CrateId id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        menus.openEditor(player, specFor(id), id);
    }

    private EditorSpec specFor(CrateId id) {
        return EditorSpec.builder()
                .layout(EditorLayouts.crateEditor(dataFolder))
                .title((viewer, subject) -> Texts.of(
                        styler,
                        crates.find(id)
                                .map(Crate::name)
                                .orElseGet(() -> com.uxplima.crates.domain.Localised.of(id.value())),
                        messages.localeOf(viewer)))
                .valueLore(VALUE_LINE)
                .blocks(
                        Keys.MENU_EDITOR_CRATE_CRUMB.path(),
                        Keys.MENU_LORE_DESCRIPTION.path(),
                        Keys.MENU_EDITOR_DESCRIPTION.path(),
                        Keys.MENU_LORE_DETAILS.path(),
                        Keys.MENU_EDITOR_ACTION.path())
                .backName(Keys.MENU_BUTTON_BACK.path())
                .properties(subject -> propertiesOf(id))
                .onBack(this::open)
                .onDelete(
                        Keys.MENU_EDITOR_DELETE.path(),
                        Keys.MENU_EDITOR_DELETE_CONFIRM.path(),
                        (viewer, subject) -> delete(viewer, id))
                .build();
    }

    private List<EditableProperty> propertiesOf(CrateId id) {
        List<EditableProperty> properties = new ArrayList<>();
        properties.add(theName(id));
        addKey(id, properties);
        addShape(id, properties);
        addVisibility(id, properties);
        addWorlds(id, properties);
        addOpening(id, properties);
        addBroadcast(id, properties);
        addBulk(id, properties);
        addSelection(id, properties);
        return List.copyOf(properties);
    }

    private EditableProperty theName(CrateId id) {
        return text(
                id,
                Keys.MENU_EDITOR_NAME,
                Material.NAME_TAG,
                "name",
                crate -> crate.name().plain());
    }

    private void addKey(CrateId id, List<EditableProperty> properties) {
        properties.add(text(
                id,
                Keys.MENU_EDITOR_KEY,
                Material.TRIPWIRE_HOOK,
                "key.id",
                crate -> crate.key().key().value(),
                CrateEditor::asIdentifier));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_KEY_AMOUNT,
                Material.TRIPWIRE_HOOK,
                "key.amount",
                1,
                64,
                crate -> crate.key().amount()));
        properties.add(pick(
                id,
                Keys.MENU_EDITOR_KEY_KIND,
                Material.NETHER_STAR,
                "key.kind",
                List.of("physical", "virtual", "either"),
                Map.of(
                        "physical", Keys.MENU_EDITOR_KEY_KIND_PHYSICAL,
                        "virtual", Keys.MENU_EDITOR_KEY_KIND_VIRTUAL,
                        "either", Keys.MENU_EDITOR_KEY_KIND_EITHER),
                crate -> crate.key().kind().name().toLowerCase(Locale.ROOT)));
    }

    private void addShape(CrateId id, List<EditableProperty> properties) {
        properties.add(pick(
                id,
                Keys.MENU_EDITOR_SHAPE,
                Material.GRASS_BLOCK,
                "shape.type",
                List.of("block", "menu"),
                Map.of("block", Keys.MENU_EDITOR_SHAPE_BLOCK, "menu", Keys.MENU_EDITOR_SHAPE_MENU),
                crate -> crate.shape() instanceof CrateShape.Block ? "block" : "menu"));
        properties.add(text(
                id,
                Keys.MENU_EDITOR_SHAPE_MATERIAL,
                Material.CHEST,
                "shape.material",
                crate -> crate.shape() instanceof CrateShape.Block block ? block.material() : "",
                CrateEditor::asMaterial));
    }

    private void addVisibility(CrateId id, List<EditableProperty> properties) {
        properties.add(pick(
                id,
                Keys.MENU_EDITOR_VISIBILITY,
                Material.ENDER_PEARL,
                "visibility.mode",
                List.of("opener", "radius", "everyone"),
                Map.of(
                        "opener", Keys.MENU_EDITOR_VISIBILITY_OPENER,
                        "radius", Keys.MENU_EDITOR_VISIBILITY_RADIUS,
                        "everyone", Keys.MENU_EDITOR_VISIBILITY_EVERYONE),
                CrateEditor::visibilityOf));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_VISIBILITY_DISTANCE,
                Material.SPYGLASS,
                "visibility.radius",
                1,
                256,
                crate -> crate.visibility() instanceof Visibility.WithinRadius radius ? radius.blocks() : 16));
    }

    private void addWorlds(CrateId id, List<EditableProperty> properties) {
        properties.add(pick(
                id,
                Keys.MENU_EDITOR_WORLDS,
                Material.MAP,
                "worlds.mode",
                List.of("blacklist", "whitelist"),
                Map.of(
                        "blacklist", Keys.MENU_EDITOR_WORLDS_BLACKLIST,
                        "whitelist", Keys.MENU_EDITOR_WORLDS_WHITELIST),
                crate -> crate.worlds().mode() == WorldFilter.Mode.WHITELIST ? "whitelist" : "blacklist"));
        properties.add(lines(
                id,
                Keys.MENU_EDITOR_WORLDS_LIST,
                Material.FILLED_MAP,
                "worlds.list",
                crate -> crate.worlds().worlds()));
    }

    private void addOpening(CrateId id, List<EditableProperty> properties) {
        properties.add(lines(id, Keys.MENU_EDITOR_COST, Material.GOLD_INGOT, "cost", Crate::cost));
        properties.add(
                lines(id, Keys.MENU_EDITOR_REQUIREMENTS, Material.IRON_BARS, "requirements", Crate::requirements));
        properties.add(lines(
                id,
                Keys.MENU_EDITOR_EFFECTS_OPEN,
                Material.NOTE_BLOCK,
                "effects.open",
                crate -> crate.effects().open()));
        properties.add(lines(
                id,
                Keys.MENU_EDITOR_EFFECTS_WIN,
                Material.FIREWORK_ROCKET,
                "effects.win",
                crate -> crate.effects().win()));
        properties.add(text(id, Keys.MENU_EDITOR_ANIMATION, Material.ENDER_EYE, "animation", Crate::animation));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_COOLDOWN,
                Material.CLOCK,
                "cooldown",
                -1,
                31_536_000,
                crate -> crate.cooldown().seconds()));
        properties.add(text(
                id,
                Keys.MENU_EDITOR_PERMISSION,
                Material.PAPER,
                "permission",
                crate -> crate.permission().orElse("")));
        properties.add(text(
                id,
                Keys.MENU_EDITOR_IDLE,
                Material.END_ROD,
                "idle-effect",
                crate -> crate.decoration().idleEffect().orElse("")));
    }

    private void addBroadcast(CrateId id, List<EditableProperty> properties) {
        properties.add(broadcast(id));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_BROADCAST_THRESHOLD,
                Material.GOAT_HORN,
                "broadcast.threshold",
                0,
                100,
                crate -> crate.broadcast().rarityThreshold() == Integer.MAX_VALUE
                        ? 0
                        : crate.broadcast().rarityThreshold()));
    }

    private void addBulk(CrateId id, List<EditableProperty> properties) {
        properties.add(noRepeat(id));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_BULK_CAP,
                Material.SHULKER_BOX,
                "bulk.cap",
                0,
                1_000,
                crate -> crate.bulk().cap().orElse(0)));
        properties.add(pick(
                id,
                Keys.MENU_EDITOR_BULK_ANNOUNCE,
                Material.NOTE_BLOCK,
                "bulk.announce",
                List.of("each", "once", "never"),
                Map.of(
                        "each", Keys.MENU_EDITOR_BULK_EACH,
                        "once", Keys.MENU_EDITOR_BULK_ONCE,
                        "never", Keys.MENU_EDITOR_BULK_NEVER),
                crate -> crate.bulk().announce().name().toLowerCase(Locale.ROOT)));
    }

    private void addSelection(CrateId id, List<EditableProperty> properties) {
        properties.add(toggle(
                id,
                Keys.MENU_EDITOR_SELECTION,
                Material.CHEST_MINECART,
                "selection.enabled",
                crate -> crate.selection().enabled()));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_SELECTION_PICKS,
                Material.LEAD,
                "selection.picks",
                1,
                54,
                crate -> crate.selection().picks()));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_SELECTION_FACES,
                Material.ITEM_FRAME,
                "selection.faces",
                1,
                54,
                crate -> crate.selection().faces()));
        properties.add(toggle(
                id,
                Keys.MENU_EDITOR_SELECTION_FACE_DOWN,
                Material.BLACK_STAINED_GLASS_PANE,
                "selection.face-down",
                crate -> crate.selection().faceDown()));
    }

    private TextProperty text(
            CrateId id, Keys label, Material icon, String path, java.util.function.Function<Crate, String> current) {
        return text(id, label, icon, path, current, written -> Optional.of(written.strip()));
    }

    private TextProperty text(
            CrateId id,
            Keys label,
            Material icon,
            String path,
            java.util.function.Function<Crate, String> current,
            java.util.function.Function<String, Optional<String>> validator) {
        return new TextProperty(
                INPUT_KEY,
                label.path(),
                label.path(),
                icon,
                () -> crates.find(id).map(current).orElse(""),
                validator,
                written -> save(id, Map.of(path, written)),
                prompt,
                scheduler);
    }

    static Optional<String> asIdentifier(String written) {
        Objects.requireNonNull(written, "written");
        String cleaned = written.strip().toLowerCase(Locale.ROOT).replace(' ', '-');
        return Identifiers.accepts(cleaned) ? Optional.of(cleaned) : Optional.empty();
    }

    private NumberProperty number(
            CrateId id,
            Keys label,
            Material icon,
            String path,
            long min,
            long max,
            java.util.function.ToLongFunction<Crate> current) {
        return new NumberProperty(
                label.path(),
                icon,
                () -> crates.find(id).map(crate -> current.applyAsLong(crate)).orElse(min),
                1,
                10,
                min,
                max,
                value -> save(id, Map.of(path, value)),
                scheduler);
    }

    private EnumProperty<String> pick(
            CrateId id,
            Keys label,
            Material icon,
            String path,
            List<String> options,
            Map<String, Keys> words,
            Function<Crate, String> current) {
        return new EnumProperty<>(
                label.path(),
                Keys.MENU_EDITOR_PICK.path(),
                icon,
                guiWords,
                options,
                () -> crates.find(id).map(current).orElse(options.get(0)),
                (viewer, option) -> nameOf(words, option),
                option -> save(id, Map.of(path, option)),
                pickerLayout().entryIcon(),
                pickerLayout().fillerIcon(),
                pickerLayout().entrySlots(),
                pickerLayout().rows(),
                scheduler);
    }

    private ListPropertyLayout pickerLayout() {
        return EditorLayouts.listSubMenu(dataFolder);
    }

    private static String nameOf(Map<String, Keys> words, String option) {
        Keys key = words.get(option);
        return key == null ? option : key.path();
    }

    private ListProperty lines(
            CrateId id, Keys label, Material icon, String path, Function<Crate, List<String>> current) {
        return new ListProperty(
                INPUT_KEY,
                label.path(),
                icon,
                guiWords,
                () -> styler.theme(),
                () -> crates.find(id).map(current).orElse(List.of()),
                written -> save(id, Map.of(path, List.copyOf(written))),
                RewardProperties.listText(),
                pickerLayout(),
                prompt,
                scheduler);
    }

    private ToggleProperty<Boolean> broadcast(CrateId id) {
        return ToggleProperty.ofBooleanPainted(
                Keys.MENU_EDITOR_BROADCAST.path(),
                Material.BELL,
                () -> crates.find(id).map(crate -> crate.broadcast().enabled()).orElse(Boolean.FALSE),
                (viewer, on) ->
                        messages.render(viewer, Boolean.TRUE.equals(on) ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF),
                Keys.MENU_EDITOR_ACTION_TOGGLE.path(),
                on -> save(id, Map.of("broadcast.enabled", on)),
                scheduler);
    }

    private static String visibilityOf(Crate crate) {
        if (crate.visibility() instanceof Visibility.WithinRadius) {
            return "radius";
        }
        return crate.visibility() instanceof Visibility.Everyone ? "everyone" : "opener";
    }

    static Optional<String> asMaterial(String written) {
        Objects.requireNonNull(written, "written");
        String cleaned = written.strip().toUpperCase(Locale.ROOT).replace(' ', '_');
        return org.bukkit.Material.matchMaterial(cleaned) == null ? Optional.empty() : Optional.of(cleaned);
    }

    private ToggleProperty<Boolean> noRepeat(CrateId id) {
        return ToggleProperty.ofBooleanPainted(
                Keys.MENU_EDITOR_NO_REPEAT.path(),
                Material.HOPPER,
                () -> crates.find(id).map(Crate::noRepeat).orElse(Boolean.FALSE),
                (viewer, on) ->
                        messages.render(viewer, Boolean.TRUE.equals(on) ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF),
                Keys.MENU_EDITOR_ACTION_TOGGLE.path(),
                on -> save(id, Map.of("no-repeat", on)),
                scheduler);
    }

    private ToggleProperty<Boolean> toggle(
            CrateId id, Keys label, Material icon, String path, java.util.function.Predicate<Crate> current) {
        return ToggleProperty.ofBooleanPainted(
                label.path(),
                icon,
                () -> crates.find(id).map(current::test).orElse(Boolean.FALSE),
                (viewer, on) ->
                        messages.render(viewer, Boolean.TRUE.equals(on) ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF),
                Keys.MENU_EDITOR_ACTION_TOGGLE.path(),
                on -> save(id, Map.of(path, on)),
                scheduler);
    }

    private void save(CrateId id, Map<String, Object> values) {
        if (writer.write(id, values)) {
            contentChanged.run();
        }
    }

    private void askForANewCrate(MenuActionContext context) {
        Player player = context.player();
        prompt.prompt(
                player,
                InputRequest.of(INPUT_KEY, Keys.MENU_EDITOR_NEW.path()),
                written -> create(player, written),
                () -> open(player));
    }

    private void create(Player player, String written) {
        Optional<String> accepted = asIdentifier(written);
        if (accepted.isEmpty()) {
            messages.send(player, Keys.EDITOR_BAD_ID, Text.placeholder("input", written));
            scheduler.entity(player, () -> open(player));
            return;
        }
        String id = accepted.get();
        CrateId crate = new CrateId(id);
        scheduler.async(() -> {
            boolean made = writer.create(crate);
            if (made) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(player, made ? Keys.EDITOR_CREATED : Keys.EDITOR_EXISTS, Text.placeholder("crate", id));
                openProperties(player, crate);
            });
        });
    }

    private void delete(Player player, CrateId id) {
        scheduler.async(() -> {
            boolean gone = writer.delete(id);
            if (gone) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(
                        player, gone ? Keys.EDITOR_DELETED : Keys.CRATE_UNKNOWN, Text.placeholder("crate", id.value()));
                open(player);
            });
        });
    }

    private String name(MenuContext context) {
        return Tooltips.line(Texts.of(styler, row(context).crate().name(), messages.localeOf(context.viewer())));
    }

    private static String icon(MenuContext context) {
        Crate crate = row(context).crate();
        return crate.shape() instanceof CrateShape.Block block
                ? block.material()
                : context.localPlaceholders().getOrDefault(ICON_MENU, DEFAULT_ICON);
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        Crate crate = row(context).crate();
        return Tooltips.of(
                styler.theme(),
                Texts.of(styler, crate.name(), messages.localeOf(viewer)),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_EDITOR_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_EDITOR_DESCRIPTION))
                        .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                        .row(
                                messages.render(viewer, Keys.MENU_EDITOR_ID_LABEL),
                                Text.mini(crate.id().value()))
                        .row(
                                messages.render(viewer, Keys.MENU_EDITOR_REWARDS_LABEL),
                                Text.mini(
                                        String.valueOf(crate.rewards().rewards().size())))
                        .action(messages.render(viewer, Keys.MENU_EDITOR_ACTION_EDIT)
                                .appendNewline()
                                .append(messages.render(viewer, Keys.MENU_EDITOR_ACTION_REWARDS)))
                        .build(),
                context);
    }

    private static CrateId crateOf(MenuActionContext context) {
        return row(context.context()).crate().id();
    }

    private static Row row(MenuContext context) {
        return context.entry(Row.class);
    }
}
