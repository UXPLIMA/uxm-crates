package com.uxplima.crates.application.port;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import com.uxplima.crates.domain.RewardId;

public interface WinCounts {

    int playerWins(UUID player, RewardId reward);

    int globalWins(RewardId reward);

    Instant playerCountedSince(UUID player, RewardId reward);

    Instant globalCountedSince(RewardId reward);

    void recordWin(UUID player, RewardId reward, Instant at);

    void forgetWin(UUID player, RewardId reward);

    void resetPlayer(UUID player, RewardId reward);

    void resetGlobal(RewardId reward);

    Set<RewardId> countedFor(UUID player);
}
