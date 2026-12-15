package com.uxplima.crates.domain.reward;

public sealed interface Guarantee {

    boolean firesAt(long openingNumber);

    record OnceAt(int opening) implements Guarantee {

        public OnceAt {
            if (opening < 1) {
                throw new IllegalArgumentException("a guaranteed opening must be at least 1, got: " + opening);
            }
        }

        @Override
        public boolean firesAt(long openingNumber) {
            return openingNumber == opening;
        }
    }

    record EveryNth(int interval) implements Guarantee {

        public EveryNth {
            if (interval < 1) {
                throw new IllegalArgumentException("a guarantee interval must be at least 1, got: " + interval);
            }
        }

        @Override
        public boolean firesAt(long openingNumber) {
            return openingNumber > 0 && openingNumber % interval == 0;
        }
    }
}
