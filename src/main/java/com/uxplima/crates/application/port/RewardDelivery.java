package com.uxplima.crates.application.port;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.reward.MoneyGrant;

public interface RewardDelivery {

    record Outcome(boolean delivered, List<ItemSpec> leftOver) {

        public Outcome {
            Objects.requireNonNull(leftOver, "leftOver");
            leftOver = List.copyOf(leftOver);
        }

        public static Outcome complete() {
            return new Outcome(true, List.of());
        }

        public static Outcome offline(List<ItemSpec> items) {
            return new Outcome(false, items);
        }

        public boolean isComplete() {
            return delivered && leftOver.isEmpty();
        }
    }

    Outcome give(UUID player, List<ItemSpec> items, List<String> commands, List<MoneyGrant> money);

    boolean hasRoomFor(UUID player, List<ItemSpec> items);
}
