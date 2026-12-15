package com.uxplima.crates.adapter.inbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.crates.adapter.outbound.Effects;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.reward.Rarity;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.text.message.Messages;

public final class OpeningEffects {

    private final Effects effects;
    private final Messages messages;

    public OpeningEffects(Effects effects, Messages messages) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void opened(Player player, Crate crate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        run(player, crate, crate.effects().open(), Optional.empty());
    }

    public void won(Player player, Crate crate, List<RewardId> wins) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(wins, "wins");
        Optional<Reward> best = rarest(crate, wins);
        if (best.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>(crate.effects().win());
        best.get().display().rarity().ifPresent(rarity -> lines.addAll(rarity.effects()));
        run(player, crate, lines, best);
    }

    private static Optional<Reward> rarest(Crate crate, List<RewardId> wins) {
        Optional<Reward> best = Optional.empty();
        int bestOrder = Integer.MIN_VALUE;
        for (RewardId won : wins) {
            Optional<Reward> reward = crate.rewards().reward(won);
            if (reward.isEmpty()) {
                continue;
            }
            int order = reward.get().display().rarity().map(Rarity::order).orElse(Integer.MIN_VALUE + 1);
            if (best.isEmpty() || order > bestOrder) {
                best = reward;
                bestOrder = order;
            }
        }
        return best;
    }

    private void run(Player player, Crate crate, List<String> lines, Optional<Reward> reward) {
        if (lines.isEmpty()) {
            return;
        }
        Locale locale = messages.localeOf(player);
        String crateName = crate.name().in(locale);
        String rewardName = reward.map(won -> won.display().name().in(locale)).orElse("");
        String rarityName = reward.flatMap(won -> won.display().rarity())
                .map(rarity -> rarity.name().in(locale))
                .orElse("");
        List<String> filled = new ArrayList<>(lines.size());
        for (String line : lines) {
            filled.add(line.replace("%player%", player.getName())
                    .replace("%crate%", crateName)
                    .replace("%reward%", rewardName)
                    .replace("%rarity%", rarityName));
        }
        effects.run(player, filled);
    }
}
