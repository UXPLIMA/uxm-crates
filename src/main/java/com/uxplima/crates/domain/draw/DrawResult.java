package com.uxplima.crates.domain.draw;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.uxplima.crates.domain.RewardId;

public record DrawResult(List<Win> wins) {

    public DrawResult {
        Objects.requireNonNull(wins, "wins");
        wins = List.copyOf(wins);
    }

    public static DrawResult empty() {
        return new DrawResult(List.of());
    }

    public boolean isEmpty() {
        return wins.isEmpty();
    }

    public List<RewardId> rewards() {
        Set<RewardId> seen = new LinkedHashSet<>();
        List<RewardId> ordered = new ArrayList<>(wins.size());
        for (Win win : wins) {
            if (seen.add(win.reward())) {
                ordered.add(win.reward());
            }
        }
        return List.copyOf(ordered);
    }
}
