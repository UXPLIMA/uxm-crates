package com.uxplima.crates.adapter.outbound;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import com.uxplima.crates.domain.GroupId;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.reward.Guarantee;
import com.uxplima.crates.domain.reward.MoneyGrant;
import com.uxplima.crates.domain.reward.Rarity;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardDisplay;
import com.uxplima.crates.domain.reward.RewardGrant;
import com.uxplima.crates.domain.reward.RewardGroup;
import com.uxplima.crates.domain.reward.RewardLimits;
import com.uxplima.crates.domain.reward.RewardTable;
import com.uxplima.crates.domain.reward.WinLimit;
import org.spongepowered.configurate.ConfigurationNode;

final class RewardFiles {

    private static final String GROUPS = "groups";
    private static final String REWARDS = "rewards";
    private static final String RARITIES = "rarities";
    private static final String NAME = "name";
    private static final String WEIGHT = "weight";
    private static final String DISPLAY = "display";
    private static final String ICON = "icon";
    private static final String LORE = "lore";
    private static final String RARITY = "rarity";
    private static final String ITEMS = "items";
    private static final String COMMANDS = "commands";

    private static final String MONEY = "money";

    private static final String PERMISSION = "permission";
    private static final String LIMITS = "limits";
    private static final String GUARANTEE = "guarantee";
    private static final String LINKED = "linked";
    private static final String FALLBACK = "fallback";
    private static final String ANNOUNCE = "announce";

    private static final String LUCK = "luck";

    private static final String COLOUR = "colour";
    private static final String ORDER = "order";
    private static final String AMOUNT = "amount";
    private static final String RESET = "reset";
    private static final String MODE = "mode";
    private static final String EVERY = "every";
    private static final String OPENING = "opening";
    private static final String DEFAULT_COLOUR = "body";

    private RewardFiles() {}

    static Map<String, Rarity> rarities(ConfigurationNode root) {
        Map<String, Rarity> found = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.node(RARITIES).childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            ConfigurationNode node = entry.getValue();
            found.put(
                    id,
                    new Rarity(
                            id,
                            ContentText.read(node.node(NAME), id),
                            node.node(COLOUR).getString(DEFAULT_COLOUR),
                            node.node(ORDER).getInt(0),
                            node.node(WEIGHT).virtual()
                                    ? java.util.OptionalDouble.empty()
                                    : java.util.OptionalDouble.of(
                                            node.node(WEIGHT).getDouble(1)),
                            strings(node.node("effects"))));
        }
        return Map.copyOf(found);
    }

    static RewardTable read(
            ConfigurationNode root, Map<String, Rarity> rarities, SharedRewards shared, Consumer<String> problems) {
        Objects.requireNonNull(root, "root");
        List<RewardGroup> groups = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.node(GROUPS).childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            ConfigurationNode node = entry.getValue();
            List<Reward> rewards = rewardsOf(node, rarities, shared, problems);
            if (rewards.isEmpty()) {
                problems.accept("the group " + id + " holds no readable reward, so it is left out");
                continue;
            }
            groups.add(new RewardGroup(new GroupId(id), ContentText.read(node.node(NAME), id), rewards));
        }
        return RewardTable.of(groups);
    }

    private static List<Reward> rewardsOf(
            ConfigurationNode group, Map<String, Rarity> rarities, SharedRewards shared, Consumer<String> problems) {
        List<Reward> rewards = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                group.node(REWARDS).childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            try {
                rewards.add(reward(id, shared.resolve(entry.getValue()), rarities));
            } catch (RuntimeException unreadable) {
                problems.accept("the reward " + id + " is left out: " + unreadable.getMessage());
            }
        }
        return rewards;
    }

    private static Reward reward(String id, ConfigurationNode node, Map<String, Rarity> rarities) {
        RewardDisplay shown = display(id, node, rarities);
        return new Reward(
                new RewardId(id),
                weightOf(node, shown),
                shown,
                new RewardGrant(
                        ItemSpecs.readList(node.node(ITEMS)),
                        strings(node.node(COMMANDS)),
                        strings(node.node(MONEY)).stream()
                                .map(MoneyGrant::parse)
                                .toList()),
                limits(node.node(LIMITS)),
                optionalString(node.node(PERMISSION)),
                guarantee(node.node(GUARANTEE)),
                strings(node.node(LINKED)).stream().map(RewardId::new).toList(),
                false,
                node.node(FALLBACK).getBoolean(false),
                node.node(ANNOUNCE).getBoolean(false),
                node.node(LUCK).getBoolean(true));
    }

    private static RewardDisplay display(String id, ConfigurationNode node, Map<String, Rarity> rarities) {
        ConfigurationNode block = node.node(DISPLAY);
        Localised name = ContentText.read(block.node(NAME), id);
        String rarityId = block.node(RARITY).getString("");
        return new RewardDisplay(
                name,
                ItemSpecs.read(block.node(ICON)),
                ContentText.readLines(block.node(LORE)),
                Optional.ofNullable(rarities.get(rarityId)),
                block.node(ORDER).getInt(RewardDisplay.DEFAULT_ORDER));
    }

    private static double weightOf(ConfigurationNode node, RewardDisplay shown) {
        if (!node.node(WEIGHT).virtual()) {
            return node.node(WEIGHT).getDouble(1);
        }
        return shown.rarity()
                .map(Rarity::weight)
                .filter(java.util.OptionalDouble::isPresent)
                .map(java.util.OptionalDouble::getAsDouble)
                .orElse(1.0);
    }

    private static RewardLimits limits(ConfigurationNode node) {
        return new RewardLimits(winLimit(node.node("player")), winLimit(node.node("global")));
    }

    private static Optional<WinLimit> winLimit(ConfigurationNode node) {
        int amount = node.node(AMOUNT).getInt(0);
        if (amount < 1) {
            return Optional.empty();
        }
        return Optional.of(new WinLimit(amount, Durations.parse(node.node(RESET).getString(""))));
    }

    private static Optional<Guarantee> guarantee(ConfigurationNode node) {
        String mode = node.node(MODE).getString("");
        int opening = node.node(OPENING).getInt(0);
        if (EVERY.equals(mode) && opening > 0) {
            return Optional.of(new Guarantee.EveryNth(opening));
        }
        if ("once".equals(mode) && opening > 0) {
            return Optional.of(new Guarantee.OnceAt(opening));
        }
        return Optional.empty();
    }

    static List<String> strings(ConfigurationNode node) {
        List<String> values = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String value = child.getString("");
            if (value != null && !value.isBlank()) {
                values.add(value);
            }
        }
        return List.copyOf(values);
    }

    static Optional<String> optionalString(ConfigurationNode node) {
        String value = node.getString("");
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
    }
}
