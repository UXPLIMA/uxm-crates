package com.uxplima.crates.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.application.port.RewardDelivery;
import com.uxplima.crates.domain.reward.PendingReward;

public final class DeliverRewards {

    public enum Result {
        DELIVERED,

        NO_ROOM,

        PARTIAL,

        GONE
    }

    private final PendingRewards pending;
    private final RewardDelivery delivery;

    public DeliverRewards(PendingRewards pending, RewardDelivery delivery) {
        this.pending = Objects.requireNonNull(pending, "pending");
        this.delivery = Objects.requireNonNull(delivery, "delivery");
    }

    public Result deliver(PendingReward row) {
        Objects.requireNonNull(row, "row");
        if (!delivery.hasRoomFor(row.player(), row.items())) {
            return Result.NO_ROOM;
        }
        RewardDelivery.Outcome outcome = delivery.give(row.player(), row.items(), row.commands(), row.money());
        if (outcome.isComplete()) {
            return pending.remove(row.player(), row.id()) ? Result.DELIVERED : Result.GONE;
        }
        pending.reduce(row.player(), row.id(), outcome.leftOver());
        return Result.PARTIAL;
    }

    public Result claim(UUID player, long id) {
        Objects.requireNonNull(player, "player");
        Optional<PendingReward> row = pending.find(player, id);
        return row.isPresent() ? deliver(row.get()) : Result.GONE;
    }

    public List<PendingReward> deliverAll(UUID player) {
        Objects.requireNonNull(player, "player");
        List<PendingReward> left = new ArrayList<>();
        for (PendingReward row : pending.of(player)) {
            if (deliver(row) != Result.DELIVERED) {
                left.add(row);
            }
        }
        return List.copyOf(left);
    }
}
