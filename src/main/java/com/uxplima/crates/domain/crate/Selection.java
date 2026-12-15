package com.uxplima.crates.domain.crate;

public record Selection(boolean enabled, int picks, int faces, boolean faceDown) {

    public static final int DEFAULT_PICKS = 1;

    public static final int DEFAULT_FACES = 9;

    private static final Selection ROLLED = new Selection(false, DEFAULT_PICKS, DEFAULT_FACES, false);

    public Selection {
        if (picks < 1) {
            throw new IllegalArgumentException("a player picks at least one reward, and this crate says " + picks);
        }
        if (faces < picks) {
            throw new IllegalArgumentException(
                    "a crate cannot show " + faces + " rewards and ask for " + picks + " of them");
        }
    }

    public static Selection rolled() {
        return ROLLED;
    }

    public int facesOver(int available) {
        return Math.min(faces, available);
    }

    public boolean wants(int takenAlready, int shown) {
        return takenAlready < Math.min(picks, shown);
    }
}
