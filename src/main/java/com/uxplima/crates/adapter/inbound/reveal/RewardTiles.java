package com.uxplima.crates.adapter.inbound.reveal;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.crates.adapter.outbound.KeyItems;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.reward.Rarity;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.gui.style.Tiles;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class RewardTiles {

    private static final String HEADER = "header";

    private final Messages messages;
    private final Styler styler;
    private final KeyItems items;

    public RewardTiles(Messages messages, Styler styler, KeyItems items) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.items = Objects.requireNonNull(items, "items");
    }

    public ItemStack of(Reward reward, Player viewer, Optional<Keys> action) {
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(action, "action");
        Locale locale = messages.localeOf(viewer);
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_REWARD_CRUMB))
                .description(messages.render(viewer, Keys.MENU_LORE_DESCRIPTION), description(reward, viewer, locale));
        Optional<Rarity> rarity = reward.display().rarity();
        if (rarity.isPresent()) {
            lore = lore.details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                    .row(
                            messages.render(viewer, Keys.MENU_REWARD_RARITY_LABEL),
                            Texts.of(styler, rarity.get().name(), locale));
        }
        if (action.isPresent()) {
            lore = lore.action(messages.render(viewer, action.get()));
        }
        Component title = Texts.of(styler, reward.display().name(), locale);
        return ItemBuilder.from(items.build(icon(reward), locale))
                .vanillaTooltip(false)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        styler.theme(),
                        title,
                        lore.build(),
                        rarity.map(Rarity::colourRole).orElse(HEADER)))
                .build();
    }

    private Component description(Reward reward, Player viewer, Locale locale) {
        List<Component> written = Texts.of(styler, reward.display().lore(), locale);
        if (written.isEmpty()) {
            return messages.render(viewer, Keys.MENU_REVEAL_DESCRIPTION);
        }
        return Component.join(JoinConfiguration.separator(Component.space()), written);
    }

    private static ItemSpec icon(Reward reward) {
        ItemSpec face = RevealFrames.faceOf(reward);
        return new ItemSpec(
                face.material(),
                face.amount(),
                Optional.empty(),
                List.of(),
                face.glow(),
                face.customModelData(),
                face.itemModel(),
                face.written());
    }
}
