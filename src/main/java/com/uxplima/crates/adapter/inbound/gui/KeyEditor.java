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

import com.uxplima.crates.adapter.outbound.KeyWriter;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.uxmlib.gui.GuiText;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class KeyEditor {

    public static final String MENU = "editor-keys";

    public static final int ROWS = 6;

    private static final String INPUT_KEY = "editor.text-field";

    private static final String VALUE_LINE = Keys.MENU_EDITOR_VALUE.defaultTemplate();

    private static final String SOURCE_KEYS = "crates:editor-keys";
    private static final String ACTION_PROPERTIES = "crates:editor-key-properties";
    private static final String ACTION_NEW = "crates:editor-key-new";
    private static final String ACTION_OPEN = "crates:editor-open-keys";

    private static final String PLACEHOLDER_ICON = "editor_key_icon";
    private static final String PLACEHOLDER_TILE = "tile_editor_key";

    public record Row(KeyDefinition key) {}

    public record View(List<Row> rows) {

        public View {
            rows = List.copyOf(rows);
        }
    }

    private final Windows windows;
    private final Menus menus;
    private final Messages messages;
    private final Styler styler;
    private final KeyCatalog keys;
    private final KeyWriter writer;
    private final CatalogTextPrompt prompt;
    private final GuiText guiWords;
    private final Path dataFolder;
    private final Runnable contentChanged;
    private final Scheduler scheduler;

    public KeyEditor(
            MenuBindings bindings,
            Windows windows,
            Menus menus,
            Messages messages,
            Styler styler,
            KeyCatalog keys,
            KeyWriter writer,
            CatalogTextPrompt prompt,
            GuiText guiWords,
            Path dataFolder,
            Runnable contentChanged,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.guiWords = Objects.requireNonNull(guiWords, "guiWords");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.contentChanged = Objects.requireNonNull(contentChanged, "contentChanged");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_KEYS, context -> context.subject(View.class).rows());
        bindings.action(ACTION_PROPERTIES, context -> openProperties(context.player(), keyOf(context)));
        bindings.action(ACTION_NEW, this::askForANewKey);
        bindings.action(ACTION_OPEN, context -> open(context.player()));
        bindings.placeholder(PLACEHOLDER_ICON, this::icon);
        bindings.placeholder(PLACEHOLDER_TILE, this::tile);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.async(() -> {
            List<Row> rows = new ArrayList<>();
            for (KeyDefinition key : keys.all()) {
                rows.add(new Row(key));
            }
            scheduler.entity(player, () -> windows.open(player, MENU, new View(rows)));
        });
    }

    public void openProperties(Player player, KeyId id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        menus.openEditor(player, specFor(id), id);
    }

    private EditorSpec specFor(KeyId id) {
        return EditorSpec.builder()
                .layout(EditorLayouts.keyEditor(dataFolder))
                .title((viewer, subject) -> Texts.of(
                        styler,
                        keys.find(id).map(KeyDefinition::name).orElseGet(() -> Localised.of(id.value())),
                        messages.localeOf(viewer)))
                .valueLore(VALUE_LINE)
                .blocks(
                        Keys.MENU_KEYEDITOR_CRUMB.path(),
                        Keys.MENU_LORE_DESCRIPTION.path(),
                        Keys.MENU_KEYEDITOR_DESCRIPTION.path(),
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

    private List<EditableProperty> propertiesOf(KeyId id) {
        List<EditableProperty> properties = new ArrayList<>();
        addTheItem(id, properties);
        addTheTrade(id, properties);
        addTheRecipe(id, properties);
        addTheWindow(id, properties);
        return List.copyOf(properties);
    }

    private void addTheItem(KeyId id, List<EditableProperty> properties) {
        properties.add(text(
                id,
                Keys.MENU_KEYEDITOR_NAME,
                Material.NAME_TAG,
                "name.en",
                key -> key.name().in(Locale.ENGLISH)));
        properties.add(text(
                id,
                Keys.MENU_KEYEDITOR_MATERIAL,
                Material.TRIPWIRE_HOOK,
                "item.material",
                key -> key.item().material(),
                CrateEditor::asMaterial));
        properties.add(number(
                id,
                Keys.MENU_KEYEDITOR_AMOUNT,
                Material.PAPER,
                "item.amount",
                1,
                64,
                key -> key.item().amount()));
        properties.add(toggle(
                id,
                Keys.MENU_KEYEDITOR_GLOW,
                Material.GLOWSTONE_DUST,
                "item.glow",
                key -> key.item().glow()));
        properties.add(lines(
                id,
                Keys.MENU_KEYEDITOR_LORE,
                Material.WRITABLE_BOOK,
                "item.lore.en",
                key -> key.item().lore().stream().map(Localised::plain).toList()));
    }

    private void addTheTrade(KeyId id, List<EditableProperty> properties) {
        properties.add(
                toggle(id, Keys.MENU_KEYEDITOR_TRADEABLE, Material.ENDER_CHEST, "tradeable", KeyDefinition::tradeable));
    }

    private void addTheRecipe(KeyId id, List<EditableProperty> properties) {
        properties.add(toggle(
                id,
                Keys.MENU_KEYEDITOR_CRAFTING,
                Material.CRAFTING_TABLE,
                "crafting.enabled",
                key -> key.crafting().enabled()));
        properties.add(toggle(
                id,
                Keys.MENU_KEYEDITOR_SHAPELESS,
                Material.BARREL,
                "crafting.shapeless",
                key -> key.crafting().shapeless()));
        properties.add(number(
                id,
                Keys.MENU_KEYEDITOR_CRAFT_AMOUNT,
                Material.HOPPER,
                "crafting.amount",
                1,
                64,
                key -> key.crafting().amount()));
        properties.add(text(
                id,
                Keys.MENU_KEYEDITOR_CRAFT_NODE,
                Material.PAPER,
                "crafting.permission",
                key -> key.crafting().permission()));
        properties.add(lines(
                id,
                Keys.MENU_KEYEDITOR_RECIPE,
                Material.CRAFTING_TABLE,
                "crafting.recipe",
                key -> key.crafting().recipe()));
    }

    private void addTheWindow(KeyId id, List<EditableProperty> properties) {
        properties.add(number(
                id,
                Keys.MENU_KEYEDITOR_ORDER,
                Material.COMPARATOR,
                "menu.order",
                0,
                1000,
                key -> key.menu().order()));
        properties.add(toggle(
                id,
                Keys.MENU_KEYEDITOR_HIDDEN,
                Material.BARRIER,
                "menu.hidden",
                key -> key.menu().hidden()));
        properties.add(lines(
                id,
                Keys.MENU_KEYEDITOR_STORE,
                Material.EMERALD,
                "menu.store.en",
                key -> key.menu().store().stream().map(Localised::plain).toList()));
        properties.add(lines(
                id,
                Keys.MENU_KEYEDITOR_LEFT,
                Material.LEVER,
                "menu.click.left",
                key -> key.menu().onLeft()));
        properties.add(lines(
                id,
                Keys.MENU_KEYEDITOR_RIGHT,
                Material.LEVER,
                "menu.click.right",
                key -> key.menu().onRight()));
    }

    private TextProperty text(KeyId id, Keys label, Material icon, String path, Function<KeyDefinition, String> now) {
        return text(id, label, icon, path, now, written -> Optional.of(written.strip()));
    }

    private TextProperty text(
            KeyId id,
            Keys label,
            Material icon,
            String path,
            Function<KeyDefinition, String> now,
            Function<String, Optional<String>> validator) {
        return new TextProperty(
                INPUT_KEY,
                label.path(),
                label.path(),
                icon,
                () -> keys.find(id).map(now).orElse(""),
                validator,
                written -> save(id, Map.of(path, written)),
                prompt,
                scheduler);
    }

    private NumberProperty number(
            KeyId id,
            Keys label,
            Material icon,
            String path,
            long min,
            long max,
            java.util.function.ToLongFunction<KeyDefinition> now) {
        return new NumberProperty(
                label.path(),
                icon,
                () -> keys.find(id).map(now::applyAsLong).orElse(min),
                1,
                10,
                min,
                max,
                value -> save(id, Map.of(path, value)),
                scheduler);
    }

    private ListProperty lines(
            KeyId id, Keys label, Material icon, String path, Function<KeyDefinition, List<String>> now) {
        return new ListProperty(
                INPUT_KEY,
                label.path(),
                icon,
                guiWords,
                () -> styler.theme(),
                () -> keys.find(id).map(now).orElse(List.of()),
                written -> save(id, Map.of(path, List.copyOf(written))),
                RewardProperties.listText(),
                EditorLayouts.listSubMenu(dataFolder),
                prompt,
                scheduler);
    }

    private ToggleProperty<Boolean> toggle(
            KeyId id, Keys label, Material icon, String path, java.util.function.Predicate<KeyDefinition> now) {
        return ToggleProperty.ofBooleanPainted(
                label.path(),
                icon,
                () -> keys.find(id).map(now::test).orElse(Boolean.FALSE),
                (viewer, on) ->
                        messages.render(viewer, Boolean.TRUE.equals(on) ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF),
                Keys.MENU_EDITOR_ACTION_TOGGLE.path(),
                on -> save(id, Map.of(path, on)),
                scheduler);
    }

    private void save(KeyId id, Map<String, Object> values) {
        if (writer.write(id, values)) {
            contentChanged.run();
        }
    }

    private void askForANewKey(MenuActionContext context) {
        Player player = context.player();
        prompt.prompt(
                player,
                InputRequest.of(INPUT_KEY, Keys.MENU_KEYEDITOR_NEW.path()),
                written -> create(player, written),
                () -> open(player));
    }

    private void create(Player player, String written) {
        Optional<String> accepted = CrateEditor.asIdentifier(written);
        if (accepted.isEmpty()) {
            messages.send(player, Keys.EDITOR_BAD_ID, Text.placeholder("input", written));
            scheduler.entity(player, () -> open(player));
            return;
        }
        KeyId key = new KeyId(accepted.get());
        scheduler.async(() -> {
            boolean made = writer.create(key);
            if (made) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(
                        player,
                        made ? Keys.EDITOR_KEY_MADE : Keys.EDITOR_KEY_THERE,
                        Text.placeholder("key", key.value()));
                openProperties(player, key);
            });
        });
    }

    private void delete(Player player, KeyId id) {
        scheduler.async(() -> {
            boolean gone = writer.delete(id);
            if (gone) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(
                        player,
                        gone ? Keys.EDITOR_KEY_GONE : Keys.EDITOR_KEY_MISSING,
                        Text.placeholder("key", id.value()));
                open(player);
            });
        });
    }

    private String icon(MenuContext context) {
        return row(context).key().item().material();
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        KeyDefinition key = row(context).key();
        return Tooltips.of(
                styler.theme(),
                Texts.of(styler, key.name(), messages.localeOf(viewer)),
                Lore.of(styler.theme())
                        .crumb(messages.render(viewer, Keys.MENU_KEYEDITOR_CRUMB))
                        .description(
                                messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                                messages.render(viewer, Keys.MENU_KEYEDITOR_DESCRIPTION))
                        .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                        .row(
                                messages.render(viewer, Keys.MENU_EDITOR_ID_LABEL),
                                Text.mini(key.id().value()))
                        .row(
                                messages.render(viewer, Keys.MENU_KEYEDITOR_CRAFTING),
                                messages.render(
                                        viewer, key.crafting().enabled() ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF))
                        .action(messages.render(viewer, Keys.MENU_EDITOR_ACTION_EDIT))
                        .build(),
                context);
    }

    private static KeyId keyOf(MenuActionContext context) {
        return row(context.context()).key().id();
    }

    private static Row row(MenuContext context) {
        return context.entry(Row.class);
    }
}
