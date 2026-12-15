package com.uxplima.crates.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToLongFunction;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.outbound.CapturedItems;
import com.uxplima.crates.adapter.outbound.CrateWriter;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.reward.Guarantee;
import com.uxplima.crates.domain.reward.MoneyGrant;
import com.uxplima.crates.domain.reward.Rarity;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.gui.GuiText;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.ActionProperty;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.EnumProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;
import com.uxplima.uxmlib.menu.property.ListPropertyText;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class RewardProperties {

    private static final String INPUT_KEY = "crates:reward-property";

    private final CrateCatalog crates;
    private final CrateWriter writer;
    private final Menus windows;
    private final CatalogTextPrompt prompt;
    private final Scheduler scheduler;
    private final Runnable contentChanged;
    private final Messages messages;
    private final Styler styler;
    private final GuiText words;
    private final EntityEditorLayout layout;
    private final ListPropertyLayout listLayout;

    public RewardProperties(
            CrateCatalog crates,
            CrateWriter writer,
            Menus windows,
            CatalogTextPrompt prompt,
            Scheduler scheduler,
            EntityEditorLayout layout,
            ListPropertyLayout listLayout,
            Messages messages,
            Styler styler,
            GuiText words,
            Runnable contentChanged) {
        this.crates = Objects.requireNonNull(crates, "crates");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.layout = Objects.requireNonNull(layout, "layout");
        this.listLayout = Objects.requireNonNull(listLayout, "listLayout");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.words = Objects.requireNonNull(words, "words");
        this.contentChanged = Objects.requireNonNull(contentChanged, "contentChanged");
    }

    public void open(Player player, CrateId crate, String group, RewardId reward, Runnable onBack) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(onBack, "onBack");
        windows.openEditor(player, spec(crate, group, reward, onBack), reward.value());
    }

    private EditorSpec spec(CrateId crate, String group, RewardId reward, Runnable onBack) {
        return EditorSpec.builder()
                .layout(layout)
                .title((viewer, subject) -> name(viewer, crate, group, reward))
                .valueLore(Keys.MENU_EDITOR_VALUE.defaultTemplate())
                .blocks(
                        Keys.MENU_EDITOR_REWARD_CRUMB.path(),
                        Keys.MENU_LORE_DESCRIPTION.path(),
                        Keys.MENU_EDITOR_REWARD_DESCRIPTION.path(),
                        Keys.MENU_LORE_DETAILS.path(),
                        Keys.MENU_EDITOR_ACTION.path())
                .backName(Keys.MENU_BUTTON_BACK.path())
                .properties(subject -> propertiesOf(crate, group, reward))
                .onBack(viewer -> onBack.run())
                .onDelete(
                        Keys.MENU_EDITOR_REWARD_DELETE.path(),
                        Keys.MENU_EDITOR_REWARD_DELETE_CONFIRM.path(),
                        (viewer, subject) -> delete(viewer, crate, group, reward, onBack))
                .build();
    }

    private net.kyori.adventure.text.Component name(Player viewer, CrateId crate, String group, RewardId reward) {
        return reward(crate, group, reward)
                .map(found -> com.uxplima.crates.adapter.outbound.Texts.of(
                        styler, found.display().name(), messages.localeOf(viewer)))
                .orElseGet(() -> Text.mini(reward.value()));
    }

    private List<EditableProperty> propertiesOf(CrateId crate, String group, RewardId reward) {
        Paths at = new Paths(crate, group, reward);
        List<EditableProperty> properties = new ArrayList<>();
        addWhatItIs(at, properties);
        addHowOftenItIsDrawn(at, properties);
        addTheGuarantee(at, properties);
        addWhatItGives(at, properties);
        addTheLimits(at, properties);
        return List.copyOf(properties);
    }

    private void addWhatItIs(Paths at, List<EditableProperty> properties) {
        properties.add(item(at));
        properties.add(icon(at));
        properties.add(new DrawnProperty(
                text(
                        at,
                        Keys.MENU_EDITOR_REWARD_NAME,
                        Material.NAME_TAG,
                        "display.name",
                        found -> found.display().name().plain()),
                this::words));
        properties.add(lines(
                at,
                Keys.MENU_EDITOR_REWARD_LORE,
                Material.WRITABLE_BOOK,
                "display.lore",
                found -> found.display().lore().stream().map(Localised::plain).toList()));
    }

    private void addHowOftenItIsDrawn(Paths at, List<EditableProperty> properties) {
        properties.add(new DrawnProperty(
                number(
                        at,
                        Keys.MENU_EDITOR_REWARD_WEIGHT,
                        Material.COMPARATOR,
                        "weight",
                        found -> Math.round(found.weight())),
                (viewer, shown) -> reward(at.crate(), at.group(), at.reward())
                                .filter(found ->
                                        found.weight() <= 0 && found.guarantee().isPresent())
                                .isPresent()
                        ? messages.render(viewer, Keys.MENU_REWARD_CHANCE_GUARANTEED)
                        : words(viewer, shown)));
        properties.add(new DrawnProperty(rarity(at), this::words));
        properties.add(new DrawnProperty(
                text(
                        at,
                        Keys.MENU_EDITOR_REWARD_PERMISSION,
                        Material.PAPER,
                        "permission",
                        found -> found.permission().orElse("")),
                (viewer, shown) -> shown.isBlank()
                        ? messages.render(viewer, Keys.MENU_EDITOR_REWARD_ANYONE)
                        : words(viewer, shown)));
        properties.add(announce(at));
    }

    private void addTheGuarantee(Paths at, List<EditableProperty> properties) {
        properties.add(guarantee(at));
        properties.add(number(
                at,
                Keys.MENU_EDITOR_REWARD_GUARANTEE_AT,
                Material.CLOCK,
                "guarantee.opening",
                found -> found.guarantee().map(RewardProperties::openingOf).orElse(0L)));
        properties.add(lines(
                at,
                Keys.MENU_EDITOR_REWARD_LINKED,
                Material.LEAD,
                "linked",
                found -> found.linked().stream().map(RewardId::value).toList()));
        properties.add(fallback(at));
        properties.add(luck(at));
    }

    private void addWhatItGives(Paths at, List<EditableProperty> properties) {
        properties.add(lines(
                at,
                Keys.MENU_EDITOR_REWARD_COMMANDS,
                Material.COMMAND_BLOCK,
                "commands",
                found -> found.grant().commands()));
        properties.add(lines(
                at,
                Keys.MENU_EDITOR_REWARD_MONEY,
                Material.GOLD_INGOT,
                "money",
                found -> found.grant().money().stream()
                        .map(paid -> paid.backend() + " " + paid.amount().toPlainString())
                        .toList()));
    }

    private void addTheLimits(Paths at, List<EditableProperty> properties) {
        properties.add(number(
                at,
                Keys.MENU_EDITOR_REWARD_PLAYER_LIMIT,
                Material.BARRIER,
                "limits.player.amount",
                found -> found.limits()
                        .perPlayer()
                        .map(limit -> (long) limit.amount())
                        .orElse(0L)));
        properties.add(number(
                at,
                Keys.MENU_EDITOR_REWARD_GLOBAL_LIMIT,
                Material.OBSIDIAN,
                "limits.global.amount",
                found -> found.limits()
                        .global()
                        .map(limit -> (long) limit.amount())
                        .orElse(0L)));
    }

    private EditableProperty item(Paths at) {
        return new DrawnProperty(
                new ActionProperty(
                        Keys.MENU_EDITOR_REWARD_ITEM.path(),
                        iconOf(at),
                        viewer -> held(at, viewer),
                        Keys.MENU_EDITOR_ACTION_ITEM.path(),
                        (viewer, reopen) -> takeFromHand(at, viewer, reopen)),
                (viewer, shown) -> reward(at.crate(), at.group(), at.reward())
                        .flatMap(found -> found.grant().items().stream().findFirst())
                        .map(item -> givesLine(viewer, item))
                        .orElseGet(() -> words(viewer, shown)));
    }

    private Component givesLine(Player viewer, ItemSpec item) {
        Material known = Material.matchMaterial(item.material());
        Component name = known == null
                ? Component.text(item.material())
                : com.uxplima.uxmlib.item.VanillaNames.of(known, messages.catalog(), messages.localeOf(viewer));
        return messages.render(
                viewer,
                Keys.MENU_EDITOR_REWARD_GIVES_ITEM,
                Text.placeholder("amount", String.valueOf(item.amount())),
                Text.component("item", name));
    }

    private Component words(Player viewer, String shown) {
        return messages.render(viewer, Keys.MENU_EDITOR_VALUE_WORDS, Text.placeholder("words", shown));
    }

    private Material iconOf(Paths at) {
        return reward(at.crate(), at.group(), at.reward())
                .flatMap(found -> found.grant().items().stream().findFirst())
                .map(ItemSpec::material)
                .map(Material::matchMaterial)
                .orElse(Material.CHEST);
    }

    private String held(Paths at, Player viewer) {
        return reward(at.crate(), at.group(), at.reward())
                .flatMap(found -> found.grant().items().stream().findFirst())
                .map(item -> item.amount() + " " + readable(item.material()))
                .orElse(word(viewer, Keys.MENU_EDITOR_REWARD_ITEM_HINT));
    }

    private void takeFromHand(Paths at, Player viewer, Runnable reopen) {
        ItemStack stack = viewer.getInventory().getItemInMainHand();
        if (stack.getType().isAir()) {
            messages.send(viewer, Keys.EDITOR_REWARD_NEEDS_AN_ITEM);
            reopen.run();
            return;
        }
        ItemSpec captured = CapturedItems.of(stack);
        scheduler.async(() -> {
            if (writer.writeRewardItem(at.crate(), at.group(), at.reward().value(), captured)) {
                contentChanged.run();
            }
            scheduler.entity(viewer, reopen);
        });
    }

    private EnumProperty<String> rarity(Paths at) {
        List<String> options = new ArrayList<>();
        options.add("");
        crates.find(at.crate())
                .ifPresent(found -> found.rewards().rewards().stream()
                        .map(reward -> reward.display().rarity())
                        .flatMap(Optional::stream)
                        .map(Rarity::id)
                        .distinct()
                        .forEach(options::add));
        rarityIdsOf(at).forEach(id -> {
            if (!options.contains(id)) {
                options.add(id);
            }
        });
        return new EnumProperty<>(
                Keys.MENU_EDITOR_REWARD_RARITY.path(),
                Keys.MENU_EDITOR_PICK.path(),
                Material.AMETHYST_SHARD,
                words,
                List.copyOf(options),
                () -> reward(at.crate(), at.group(), at.reward())
                        .flatMap(found -> found.display().rarity())
                        .map(Rarity::id)
                        .orElse(""),
                (viewer, option) -> option.isEmpty() ? word(viewer, Keys.MENU_EDITOR_REWARD_RARITY_NONE) : option,
                option -> save(at, "display.rarity", option),
                listLayout.entryIcon(),
                listLayout.fillerIcon(),
                listLayout.entrySlots(),
                listLayout.rows(),
                scheduler);
    }

    private List<String> rarityIdsOf(Paths at) {
        return crates.find(at.crate())
                .map(found -> found.rewards().rewards().stream()
                        .map(reward -> reward.display().rarity())
                        .flatMap(Optional::stream)
                        .map(Rarity::id)
                        .distinct()
                        .toList())
                .orElse(List.of());
    }

    private EditableProperty icon(Paths at) {
        return new DrawnProperty(
                new ActionProperty(
                        Keys.MENU_EDITOR_REWARD_ICON.path(),
                        reward(at.crate(), at.group(), at.reward())
                                .flatMap(found -> found.display().icon())
                                .map(ItemSpec::material)
                                .map(Material::matchMaterial)
                                .orElse(Material.ITEM_FRAME),
                        viewer -> reward(at.crate(), at.group(), at.reward())
                                .flatMap(found -> found.display().icon())
                                .map(shown -> shown.amount() + " " + readable(shown.material()))
                                .orElse(word(viewer, Keys.MENU_EDITOR_REWARD_ICON_HINT)),
                        Keys.MENU_EDITOR_ACTION_ITEM.path(),
                        (viewer, reopen) -> takeIconFromHand(at, viewer, reopen)),
                (viewer, shown) -> reward(at.crate(), at.group(), at.reward())
                        .flatMap(found -> found.display().icon())
                        .map(item -> givesLine(viewer, item))
                        .orElseGet(() -> words(viewer, shown)));
    }

    private void takeIconFromHand(Paths at, Player viewer, Runnable reopen) {
        ItemStack stack = viewer.getInventory().getItemInMainHand();
        if (stack.getType().isAir()) {
            messages.send(viewer, Keys.EDITOR_REWARD_NEEDS_AN_ITEM);
            reopen.run();
            return;
        }
        ItemSpec captured = CapturedItems.of(stack);
        scheduler.async(() -> {
            save(at, "display.icon.material", captured.material());
            save(at, "display.icon.amount", captured.amount());
            scheduler.entity(viewer, reopen);
        });
    }

    private static long openingOf(Guarantee guarantee) {
        return guarantee instanceof Guarantee.EveryNth every
                ? every.interval()
                : ((Guarantee.OnceAt) guarantee).opening();
    }

    private EnumProperty<String> guarantee(Paths at) {
        return new EnumProperty<>(
                Keys.MENU_EDITOR_REWARD_GUARANTEE.path(),
                Keys.MENU_EDITOR_PICK.path(),
                Material.CLOCK,
                words,
                List.of("", "once", "every"),
                () -> reward(at.crate(), at.group(), at.reward())
                        .flatMap(Reward::guarantee)
                        .map(found -> found instanceof Guarantee.EveryNth ? "every" : "once")
                        .orElse(""),
                (viewer, option) -> guaranteeLine(at, viewer, option),
                option -> save(at, "guarantee.mode", option),
                listLayout.entryIcon(),
                listLayout.fillerIcon(),
                listLayout.entrySlots(),
                listLayout.rows(),
                scheduler);
    }

    private static Keys guaranteeWord(String option) {
        return switch (option) {
            case "once" -> Keys.MENU_EDITOR_REWARD_GUARANTEE_ONCE;
            case "every" -> Keys.MENU_EDITOR_REWARD_GUARANTEE_EVERY;
            default -> Keys.MENU_EDITOR_REWARD_GUARANTEE_NONE;
        };
    }

    private String guaranteeLine(Paths at, Player viewer, String option) {
        Optional<Guarantee> held = reward(at.crate(), at.group(), at.reward()).flatMap(Reward::guarantee);
        if (held.isPresent()) {
            Guarantee found = held.get();
            boolean every = found instanceof Guarantee.EveryNth;
            if (option.equals(every ? "every" : "once")) {
                return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                        .serialize(messages.render(
                                viewer,
                                every
                                        ? Keys.MENU_EDITOR_REWARD_GUARANTEED_EVERY
                                        : Keys.MENU_EDITOR_REWARD_GUARANTEED_ONCE,
                                Text.placeholder("opening", String.valueOf(openingOf(found)))));
            }
        }
        return word(viewer, guaranteeWord(option));
    }

    private String word(Player viewer, Keys key) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(messages.render(viewer, key));
    }

    private static String readable(String material) {
        String name = material.contains(":") ? material.substring(material.indexOf(':') + 1) : material;
        String spaced =
                name.toLowerCase(java.util.Locale.ROOT).replace('_', ' ').strip();
        return spaced.isEmpty() ? material : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private ToggleProperty<Boolean> luck(Paths at) {
        return ToggleProperty.ofBooleanPainted(
                Keys.MENU_EDITOR_REWARD_LUCK.path(),
                Material.RABBIT_FOOT,
                () -> reward(at.crate(), at.group(), at.reward())
                        .map(Reward::luck)
                        .orElse(Boolean.TRUE),
                (viewer, on) ->
                        messages.render(viewer, Boolean.TRUE.equals(on) ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF),
                Keys.MENU_EDITOR_ACTION_TOGGLE.path(),
                on -> save(at, "luck", on),
                scheduler);
    }

    private ToggleProperty<Boolean> fallback(Paths at) {
        return ToggleProperty.ofBooleanPainted(
                Keys.MENU_EDITOR_REWARD_FALLBACK.path(),
                Material.STRUCTURE_VOID,
                () -> reward(at.crate(), at.group(), at.reward())
                        .map(Reward::fallback)
                        .orElse(Boolean.FALSE),
                (viewer, on) ->
                        messages.render(viewer, Boolean.TRUE.equals(on) ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF),
                Keys.MENU_EDITOR_ACTION_TOGGLE.path(),
                on -> save(at, "fallback", on),
                scheduler);
    }

    private ToggleProperty<Boolean> announce(Paths at) {
        return ToggleProperty.ofBooleanPainted(
                Keys.MENU_EDITOR_REWARD_ANNOUNCE.path(),
                Material.BELL,
                () -> reward(at.crate(), at.group(), at.reward())
                        .map(Reward::announce)
                        .orElse(Boolean.FALSE),
                (viewer, on) ->
                        messages.render(viewer, Boolean.TRUE.equals(on) ? Keys.MENU_EDITOR_ON : Keys.MENU_EDITOR_OFF),
                Keys.MENU_EDITOR_ACTION_TOGGLE.path(),
                on -> save(at, "announce", on),
                scheduler);
    }

    private TextProperty text(Paths at, Keys label, Material icon, String path, Function<Reward, String> current) {
        return new TextProperty(
                INPUT_KEY,
                label.path(),
                label.path(),
                icon,
                () -> reward(at.crate(), at.group(), at.reward()).map(current).orElse(""),
                written -> Optional.of(written.strip()),
                written -> save(at, path, written),
                prompt,
                scheduler);
    }

    private ListProperty lines(
            Paths at, Keys label, Material icon, String path, Function<Reward, List<String>> current) {
        boolean money = "money".equals(path);
        return new ListProperty(
                INPUT_KEY,
                label.path(),
                icon,
                words,
                styler::theme,
                () -> reward(at.crate(), at.group(), at.reward()).map(current).orElse(List.of()),
                written -> save(at, path, money ? onlyReadableMoney(written) : List.copyOf(written)),
                listText(),
                listLayout,
                prompt,
                scheduler);
    }

    static ListPropertyText listText() {
        return new ListPropertyText(
                Keys.MENU_EDITOR_LIST_TITLE.path(),
                Keys.MENU_EDITOR_LIST_ENTRY.path(),
                Keys.MENU_EDITOR_LIST_HINTS.path(),
                Keys.MENU_EDITOR_LIST_ADD.path(),
                Keys.MENU_EDITOR_LIST_ADD_PROMPT.path(),
                Keys.MENU_EDITOR_LIST_EDIT_PROMPT.path(),
                Keys.MENU_EDITOR_LIST_REMOVE_CONFIRM.path(),
                Keys.MENU_BUTTON_BACK.path(),
                Keys.MENU_EDITOR_LIST_EMPTY.path(),
                Keys.MENU_EDITOR_ACTION_LIST.path());
    }

    private static List<String> onlyReadableMoney(List<String> written) {
        List<String> kept = new ArrayList<>(written.size());
        for (String line : written) {
            try {
                MoneyGrant.parse(line.strip());
                kept.add(line.strip());
            } catch (IllegalArgumentException refused) {
                // ignored
            }
        }
        return List.copyOf(kept);
    }

    private NumberProperty number(Paths at, Keys label, Material icon, String path, ToLongFunction<Reward> current) {
        return new NumberProperty(
                label.path(),
                icon,
                () -> reward(at.crate(), at.group(), at.reward())
                        .map(current::applyAsLong)
                        .orElse(0L),
                1,
                10,
                0,
                1_000_000,
                value -> save(at, path, value),
                scheduler);
    }

    private Optional<Reward> reward(CrateId crate, String group, RewardId reward) {
        Objects.requireNonNull(group, "group");
        return crates.find(crate).flatMap(found -> found.rewards().reward(reward));
    }

    private void delete(Player viewer, CrateId crate, String group, RewardId reward, Runnable onBack) {
        if (isTheLast(crate)) {
            messages.send(viewer, Keys.EDITOR_REWARD_IS_THE_LAST);
            onBack.run();
            return;
        }
        scheduler.async(() -> {
            if (writer.removeReward(crate, group, reward.value())) {
                contentChanged.run();
            }
            scheduler.entity(viewer, () -> {
                messages.send(viewer, Keys.EDITOR_REWARD_REMOVED, Text.placeholder("reward", reward.value()));
                onBack.run();
            });
        });
    }

    private boolean isTheLast(CrateId crate) {
        return crates.find(crate).map(found -> found.rewards().rewards().size()).orElse(0) <= 1;
    }

    private void save(Paths at, String path, Object value) {
        if (writer.write(at.crate(), Map.of(at.prefix() + path, value))) {
            contentChanged.run();
        }
    }

    private record Paths(CrateId crate, String group, RewardId reward) {

        String prefix() {
            return "groups." + group + ".rewards." + reward.value() + ".";
        }
    }
}
