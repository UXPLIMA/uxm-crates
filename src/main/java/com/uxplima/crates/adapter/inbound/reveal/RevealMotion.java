package com.uxplima.crates.adapter.inbound.reveal;

import java.util.Objects;

import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.uxmlib.hologram.Easing;

public final class RevealMotion {

    private static final double FULL_TURN = 2 * Math.PI;

    private RevealMotion() {}

    public static IdleMotion at(Animation animation, double progress) {
        Objects.requireNonNull(animation, "animation");
        double t = RevealEasing.of(animation.easing()).apply(progress);
        if (animation.path().isPresent()) {
            return Paths.along(animation.path().get(), t, animation.spread(), animation.rise());
        }
        return switch (animation.reveal()) {
            case WORLD_ORBIT ->
                new IdleMotion((float) (Math.cos(t * FULL_TURN) * animation.spread()), 0, (float)
                        (Math.sin(t * FULL_TURN) * animation.spread()));
            case WORLD_PILLAR -> new IdleMotion(0, (float) (t * animation.rise()), 0);
            default -> new IdleMotion(0, 0, 0);
        };
    }

    public static int face(Easing easing, double progress, int faces) {
        Objects.requireNonNull(easing, "easing");
        if (faces < 1) {
            throw new IllegalArgumentException("a strip has at least one face, got: " + faces);
        }
        int last = faces - 1;
        return (int) Math.min(last, Math.floor(easing.apply(progress) * last));
    }
}
