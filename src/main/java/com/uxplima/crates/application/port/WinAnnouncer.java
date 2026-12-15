package com.uxplima.crates.application.port;

import java.util.UUID;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.RewardId;

public interface WinAnnouncer {

    void announce(UUID player, CrateId crate, RewardId reward);
}
