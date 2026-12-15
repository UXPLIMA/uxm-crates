package com.uxplima.crates.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.outbound.CapturedItems;
import com.uxplima.crates.adapter.outbound.CrateWriter;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardGroup;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.gui.style.Tiles;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.VanillaNames;
import com.uxplima.uxmlib.menu.EntityListSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class RewardList {

    private final Menus menus;
    private final Messages messages;
    private final Styler styler;
    private final CrateCatalog crates;
    private final CrateWriter writer;
    private final Path dataFolder;
    private final Runnable contentChanged;
    private final Scheduler scheduler;
    private final RewardProperties properties;

    public RewardList(
            Menus menus,
            Messages messages,
            Styler styler,
            CrateCatalog crates,
            CrateWriter writer,
            Path dataFolder,
            Runnable contentChanged,
            Scheduler scheduler,
            RewardProperties properties) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.contentChanged = Objects.requireNonNull(contentChanged, "contentChanged");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.properties = Objects.requireNonNull(properties, "properties");
    }

    public void open(Player player, CrateId id, Runnable onBack) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(onBack, "onBack");
        Optional<Crate> found = crates.find(id);
        if (found.isEmpty()) {
            messages.send(player, Keys.CRATE_UNKNOWN, Text.placeholder("crate", id.value()));
            return;
        }
        menus.openList(player, spec(player, id, groupOf(found.get()), onBack));
    }

    private static String groupOf(Crate crate) {
        List<RewardGroup> groups = crate.rewards().groups();
        return groups.isEmpty() ? "default" : groups.get(0).id().value();
    }

    private EntityListSpec spec(Player player, CrateId id, String group, Runnable onBack) {
        EditorLayouts.Rewards layout = EditorLayouts.rewardList(dataFolder);
        return EntityListSpec.builder()
                .title(title(player, id))
                .rows(layout.rows())
                .contentSlots(layout.contentSlots())
                .navigation(layout.previousSlot(), layout.nextSlot(), layout.navIcon())
                .navNames(
                        messages.render(player, Keys.MENU_BUTTON_PREVIOUS),
                        messages.render(player, Keys.MENU_BUTTON_NEXT))
                .filler(layout.filler())
                .entities(() -> rewardsOf(id))
                .iconRenderer((viewer, entity) -> tile(viewer, id, (Reward) entity))
                .onSelect((viewer, entity) -> edit(viewer, id, group, (Reward) entity, onBack))
                .onCreate(
                        layout.createSlot(),
                        layout.createIcon(),
                        messages.render(player, Keys.MENU_EDITOR_REWARD_CREATE),
                        viewer -> create(viewer, id, group, onBack))
                .extraButtons(List.of(new EntityListSpec.ExtraButton(
                        layout.backSlot(),
                        ItemBuilder.of(layout.backIcon())
                                .name(messages.render(player, Keys.MENU_BUTTON_BACK))
                                .build(),
                        viewer -> onBack.run())))
                .build();
    }

    private Component title(Player viewer, CrateId id) {
        return Texts.of(
                styler,
                crates.find(id).map(Crate::name).orElseGet(() -> Localised.of(id.value())),
                messages.localeOf(viewer));
    }

    private List<Object> rewardsOf(CrateId id) {
        List<Object> found = new ArrayList<>();
        crates.find(id)
                .map(crate -> crate.rewards().groups())
                .filter(groups -> !groups.isEmpty())
                .ifPresent(groups -> found.addAll(groups.get(0).rewards()));
        return found;
    }

    private ItemStack tile(Player viewer, CrateId id, Reward reward) {
        ItemSpec face = faceOf(reward);
        Component title = Texts.of(styler, reward.display().name(), messages.localeOf(viewer));
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_EDITOR_REWARD_TILE_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, Keys.MENU_EDITOR_REWARD_TILE_DESCRIPTION))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                .row(
                        messages.render(viewer, Keys.MENU_EDITOR_ID_LABEL),
                        fact(viewer, reward.id().value()))
                .row(messages.render(viewer, Keys.MENU_EDITOR_REWARD_CHANCE_LABEL), chance(viewer, id, reward))
                .row(messages.render(viewer, Keys.MENU_EDITOR_REWARD_GIVES_LABEL), gives(viewer, reward));
        reward.guarantee()
                .ifPresent(guarantee -> lore.row(
                        messages.render(viewer, Keys.MENU_EDITOR_REWARD_GUARANTEE),
                        switch (guarantee) {
                            case com.uxplima.crates.domain.reward.Guarantee.EveryNth every ->
                                messages.render(
                                        viewer,
                                        Keys.MENU_EDITOR_REWARD_GUARANTEED_EVERY,
                                        Text.placeholder("opening", String.valueOf(every.interval())));
                            case com.uxplima.crates.domain.reward.Guarantee.OnceAt once ->
                                messages.render(
                                        viewer,
                                        Keys.MENU_EDITOR_REWARD_GUARANTEED_ONCE,
                                        Text.placeholder("opening", String.valueOf(once.opening())));
                        }));
        reward.display()
                .rarity()
                .ifPresent(rarity -> lore.row(
                        messages.render(viewer, Keys.MENU_EDITOR_REWARD_RARITY),
                        Texts.of(styler, rarity.name(), messages.localeOf(viewer))));
        return ItemBuilder.of(material(face))
                .amount(face.amount())
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        styler.theme(),
                        title,
                        lore.action(messages.render(viewer, Keys.MENU_EDITOR_REWARD_TILE_ACTION))
                                .build()))
                .build();
    }

    private static ItemSpec faceOf(Reward reward) {
        return reward.display()
                .icon()
                .orElseGet(() -> reward.grant().items().isEmpty()
                        ? ItemSpec.of(Material.PAPER.name(), 1)
                        : reward.grant().items().get(0));
    }

    private static Material material(ItemSpec face) {
        Material found = Material.matchMaterial(face.material());
        return found == null ? Material.PAPER : found;
    }

    private Component chance(Player viewer, CrateId id, Reward reward) {
        double total = crates.find(id)
                .map(crate -> crate.rewards().groups())
                .filter(groups -> !groups.isEmpty())
                .map(groups -> groups.get(0).rewards().stream()
                        .mapToDouble(Reward::weight)
                        .sum())
                .orElse(0d);
        double share = total <= 0 ? 0 : reward.weight() / total * 100;
        if (reward.weight() <= 0 && reward.guarantee().isPresent()) {
            return messages.render(viewer, Keys.MENU_REWARD_CHANCE_GUARANTEED);
        }
        return messages.render(
                viewer,
                Keys.MENU_REWARD_CHANCE_VALUE,
                Text.placeholder("chance", String.format(Locale.ROOT, "%.2f", share)));
    }

    private Component gives(Player viewer, Reward reward) {
        List<Component> named = new ArrayList<>();
        for (ItemSpec item : reward.grant().items()) {
            Material known = Material.matchMaterial(item.material());
            Component name = known == null
                    ? Component.text(item.material())
                    : VanillaNames.of(known, messages.catalog(), messages.localeOf(viewer));
            named.add(messages.render(
                    viewer,
                    Keys.MENU_EDITOR_REWARD_GIVES_ITEM,
                    Text.placeholder("amount", String.valueOf(item.amount())),
                    Text.component("item", name)));
        }
        reward.grant()
                .money()
                .forEach(paid -> named.add(messages.render(
                        viewer,
                        Keys.MENU_EDITOR_REWARD_GIVES_ITEM,
                        Text.placeholder("amount", paid.amount().toPlainString()),
                        Text.component("item", Component.text(paid.backend())))));
        if (named.isEmpty()) {
            named.add(messages.render(viewer, Keys.MENU_EDITOR_REWARD_EMPTY));
        }
        return Tooltips.joined(named, Text.mini(", "));
    }

    private Component fact(Player viewer, String word) {
        return messages.render(viewer, Keys.MENU_EDITOR_REWARD_FACT, Text.placeholder("fact", word));
    }

    private void edit(Player player, CrateId id, String group, Reward reward, Runnable onBack) {
        properties.open(player, id, group, reward.id(), () -> open(player, id, onBack));
    }

    private void create(Player player, CrateId id, String group, Runnable onBack) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            messages.send(player, Keys.EDITOR_REWARD_NEEDS_AN_ITEM);
            return;
        }
        ItemSpec captured = CapturedItems.of(held);
        scheduler.async(() -> {
            Optional<String> written = writer.addReward(id, group, captured);
            if (written.isPresent()) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> announce(player, id, group, written, onBack));
        });
    }

    private void announce(Player player, CrateId id, String group, Optional<String> written, Runnable onBack) {
        if (written.isEmpty()) {
            messages.send(player, Keys.MENU_UNAVAILABLE);
            return;
        }
        messages.send(player, Keys.EDITOR_REWARD_ADDED, Text.placeholder("reward", written.get()));
        properties.open(player, id, group, new RewardId(written.get()), () -> open(player, id, onBack));
    }
}
