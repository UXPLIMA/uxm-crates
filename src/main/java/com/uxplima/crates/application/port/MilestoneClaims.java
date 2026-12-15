package com.uxplima.crates.application.port;

import java.util.Set;
import java.util.UUID;

import com.uxplima.crates.domain.milestone.MilestoneScope;

public interface MilestoneClaims {

    boolean claimed(UUID player, MilestoneScope scope, int openings);

    boolean claim(UUID player, MilestoneScope scope, int openings);

    Set<Integer> claimedOf(UUID player, MilestoneScope scope);
}
