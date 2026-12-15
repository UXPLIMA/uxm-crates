package com.uxplima.crates.domain.draw;

import java.util.Objects;

import com.uxplima.crates.domain.GroupId;
import com.uxplima.crates.domain.RewardId;

public sealed interface Win {

    RewardId reward();

    double chance();

    record Drawn(GroupId group, RewardId reward, double chance) implements Win {

        public Drawn {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(reward, "reward");
        }
    }

    record Guaranteed(GroupId group, RewardId reward) implements Win {

        public Guaranteed {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(reward, "reward");
        }

        @Override
        public double chance() {
            return 1;
        }
    }

    record Fallback(GroupId group, RewardId reward) implements Win {

        public Fallback {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(reward, "reward");
        }

        @Override
        public double chance() {
            return 1;
        }
    }

    record Chosen(GroupId group, RewardId reward) implements Win {

        public Chosen {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(reward, "reward");
        }

        @Override
        public double chance() {
            return 1;
        }
    }

    record Linked(RewardId reward, RewardId from) implements Win {

        public Linked {
            Objects.requireNonNull(reward, "reward");
            Objects.requireNonNull(from, "from");
        }

        @Override
        public double chance() {
            return 1;
        }
    }
}
