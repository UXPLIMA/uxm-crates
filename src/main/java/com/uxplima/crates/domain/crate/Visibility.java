package com.uxplima.crates.domain.crate;

public sealed interface Visibility {

    boolean covers(double distanceInBlocks);

    record OpenerOnly() implements Visibility {

        @Override
        public boolean covers(double distanceInBlocks) {
            return false;
        }
    }

    record WithinRadius(int blocks) implements Visibility {

        public WithinRadius {
            if (blocks < 1) {
                throw new IllegalArgumentException("a visibility radius is at least one block, got: " + blocks);
            }
        }

        @Override
        public boolean covers(double distanceInBlocks) {
            return distanceInBlocks >= 0 && distanceInBlocks <= blocks;
        }
    }

    record Everyone() implements Visibility {

        @Override
        public boolean covers(double distanceInBlocks) {
            return distanceInBlocks >= 0;
        }
    }
}
