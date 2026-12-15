package com.uxplima.crates.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.reward.PendingReward;

public interface PendingRewards {

    PendingReward add(PendingReward reward);

    List<PendingReward> of(UUID player);

    int count(UUID player);

    Optional<PendingReward> find(UUID player, long id);

    boolean remove(UUID player, long id);

    void reduce(UUID player, long id, List<ItemSpec> remaining);
}
