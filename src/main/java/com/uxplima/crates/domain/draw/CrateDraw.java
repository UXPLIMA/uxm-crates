package com.uxplima.crates.domain.draw;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.reward.Guarantee;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.crates.domain.reward.RewardGroup;
import com.uxplima.crates.domain.reward.RewardTable;

public final class CrateDraw {

    private final EffectiveWeights weights;

    public CrateDraw(EffectiveWeights weights) {
        this.weights = Objects.requireNonNull(weights, "weights");
    }

    public static CrateDraw over(RewardTable table) {
        return new CrateDraw(new EffectiveWeights(table));
    }

    public EffectiveWeights weights() {
        return weights;
    }

    public DrawResult draw(DrawRequest request, RandomSource random) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(random, "random");

        RewardTable table = weights.table();
        List<Win> wins = new ArrayList<>();
        Set<RewardId> alreadyWon = new LinkedHashSet<>();

        for (RewardGroup group : table.groups()) {
            Optional<Win> win = fromGroup(group, request, random, alreadyWon);
            if (win.isEmpty()) {
                continue;
            }
            Win decided = win.get();
            wins.add(decided);
            alreadyWon.add(decided.reward());
            addLinked(table, decided.reward(), request, wins, alreadyWon);
        }
        return new DrawResult(wins);
    }

    private Optional<Win> fromGroup(
            RewardGroup group, DrawRequest request, RandomSource random, Set<RewardId> alreadyWon) {
        Optional<Reward> promised = guaranteed(group, request);
        if (promised.isPresent()) {
            return Optional.of(new Win.Guaranteed(group.id(), promised.get().id()));
        }
        Optional<Win> rolled = roll(group, request, random, alreadyWon);
        if (rolled.isPresent()) {
            return rolled;
        }
        return weights.table()
                .fallback()
                .filter(fallback -> givable(fallback, request))
                .map(fallback -> new Win.Fallback(group.id(), fallback.id()));
    }

    private Optional<Reward> guaranteed(RewardGroup group, DrawRequest request) {
        for (Reward reward : group.rewards()) {
            Optional<Guarantee> guarantee = reward.guarantee();
            if (guarantee.isPresent() && guarantee.get().firesAt(request.openingNumber()) && givable(reward, request)) {
                return Optional.of(reward);
            }
        }
        return Optional.empty();
    }

    private Optional<Win> roll(RewardGroup group, DrawRequest request, RandomSource random, Set<RewardId> alreadyWon) {
        List<Reward> candidates = candidates(group, request, request.noRepeat() ? alreadyWon : Set.of());
        if (candidates.isEmpty() && request.noRepeat()) {
            candidates = candidates(group, request, Set.of());
        }
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        double total = 0;
        for (Reward candidate : candidates) {
            total += weights.of(candidate, request.eligibility());
        }
        double roll = random.next() * total;
        double seen = 0;
        for (Reward candidate : candidates) {
            double weight = weights.of(candidate, request.eligibility());
            seen += weight;
            if (roll < seen) {
                return Optional.of(new Win.Drawn(group.id(), candidate.id(), weight / total));
            }
        }
        Reward last = candidates.get(candidates.size() - 1);
        return Optional.of(new Win.Drawn(group.id(), last.id(), weights.of(last, request.eligibility()) / total));
    }

    private List<Reward> candidates(RewardGroup group, DrawRequest request, Set<RewardId> excluded) {
        List<Reward> candidates = new ArrayList<>(group.rewards().size());
        for (Reward reward : group.rewards()) {
            if (excluded.contains(reward.id())) {
                continue;
            }
            if (weights.of(reward, request.eligibility()) > 0) {
                candidates.add(reward);
            }
        }
        return candidates;
    }

    private void addLinked(
            RewardTable table, RewardId winner, DrawRequest request, List<Win> wins, Set<RewardId> alreadyWon) {
        Optional<Reward> won = table.reward(winner);
        if (won.isEmpty()) {
            return;
        }
        for (RewardId linked : won.get().linked()) {
            Optional<Reward> target = table.reward(linked);
            if (target.isEmpty() || !givable(target.get(), request) || !alreadyWon.add(linked)) {
                continue;
            }
            wins.add(new Win.Linked(linked, winner));
        }
    }

    private static boolean givable(Reward reward, DrawRequest request) {
        if (request.eligibility().isExhausted(reward.id())) {
            return false;
        }
        return reward.permission().isEmpty()
                || request.eligibility().hasPermission(reward.permission().get());
    }
}
