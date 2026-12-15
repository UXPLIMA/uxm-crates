package com.uxplima.crates.adapter.inbound.reveal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.crates.domain.draw.RandomSource;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardTable;

public final class RevealFrames {

    private RevealFrames() {}

    public static List<ItemSpec> of(
            Animation animation, RewardTable table, Reward winner, RandomSource random, int frames) {
        Objects.requireNonNull(animation, "animation");
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(random, "random");
        Supplier<ItemSpec> faces = faces(animation, table, winner, random);
        List<ItemSpec> reel = new ArrayList<>(Math.max(1, frames));
        for (int frame = 0; frame < Math.max(0, frames - 1); frame++) {
            reel.add(faces.get());
        }
        reel.add(faceOf(winner));
        return List.copyOf(reel);
    }

    public static Supplier<ItemSpec> faces(Animation animation, RewardTable table, Reward winner, RandomSource random) {
        Objects.requireNonNull(animation, "animation");
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(random, "random");
        List<ItemSpec> named = namedDecoys(animation);
        List<Double> weights = weightsOf(animation, table);
        List<ItemSpec> pool = named.isEmpty() ? facesOf(table) : named;
        ItemSpec fallback = faceOf(winner);
        return () -> pool.isEmpty() ? fallback : pool.get(pick(weights, random));
    }

    public static ItemSpec faceOf(Reward reward) {
        Objects.requireNonNull(reward, "reward");
        List<ItemSpec> items = reward.grant().items();
        ItemSpec item =
                reward.display().icon().orElseGet(() -> items.isEmpty() ? ItemSpec.of("PAPER", 1) : items.get(0));
        return new ItemSpec(
                item.material(),
                item.amount(),
                item.name().or(() -> Optional.of(reward.display().name())),
                item.lore().isEmpty() ? reward.display().lore() : item.lore(),
                item.glow(),
                item.customModelData(),
                item.itemModel(),
                item.written());
    }

    private static List<ItemSpec> namedDecoys(Animation animation) {
        List<ItemSpec> faces = new ArrayList<>(animation.decoyMaterials().size());
        for (String material : animation.decoyMaterials()) {
            faces.add(ItemSpec.of(material, 1));
        }
        return List.copyOf(faces);
    }

    private static List<ItemSpec> facesOf(RewardTable table) {
        List<ItemSpec> faces = new ArrayList<>();
        for (Reward reward : table.rewards()) {
            faces.add(faceOf(reward));
        }
        return List.copyOf(faces);
    }

    private static List<Double> weightsOf(Animation animation, RewardTable table) {
        if (!animation.decoyMaterials().isEmpty()) {
            return java.util.Collections.nCopies(animation.decoyMaterials().size(), 1.0);
        }
        List<Double> weights = new ArrayList<>();
        for (Reward reward : table.rewards()) {
            weights.add(reward.weight());
        }
        return List.copyOf(weights);
    }

    private static int pick(List<Double> weights, RandomSource random) {
        double total = 0;
        for (double weight : weights) {
            total += weight;
        }
        if (total <= 0) {
            return Math.max(0, Math.min(weights.size() - 1, (int) (random.next() * weights.size())));
        }
        double roll = random.next() * total;
        double seen = 0;
        for (int index = 0; index < weights.size(); index++) {
            seen += weights.get(index);
            if (roll < seen) {
                return index;
            }
        }
        return weights.size() - 1;
    }
}
