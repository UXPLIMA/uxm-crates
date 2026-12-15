package com.uxplima.crates.adapter.inbound.reveal;

import java.util.Objects;

import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.crates.domain.animation.Reveal;

public record IdleMotion(float x, float y, float z) {

    private static final double BOB_SHARE = 0.25;

    private static final double FULL_TURN = 2 * Math.PI;

    public static IdleMotion of(Animation animation, int frame, int frames) {
        Objects.requireNonNull(animation, "animation");
        if (frames < 1) {
            throw new IllegalArgumentException("an idle effect has at least one frame, got: " + frames);
        }
        if (animation.path().isPresent()) {
            return Paths.at(animation.path().get(), frame, frames, animation.spread(), animation.rise());
        }
        double turn = Math.floorMod(frame, frames) / (double) frames;
        return switch (animation.reveal()) {
            case WORLD_ORBIT -> orbit(turn, animation.spread());
            case WORLD_PILLAR -> new IdleMotion(0, (float) (triangle(turn) * animation.rise()), 0);
            default -> new IdleMotion(0, (float) (Math.sin(turn * FULL_TURN) * animation.rise() * BOB_SHARE), 0);
        };
    }

    public static boolean isDrawnInTheWorld(Reveal reveal) {
        return !reveal.isDrawnInAWindow();
    }

    private static IdleMotion orbit(double turn, double spread) {
        return new IdleMotion(
                (float) (Math.cos(turn * FULL_TURN) * spread), 0, (float) (Math.sin(turn * FULL_TURN) * spread));
    }

    private static double triangle(double turn) {
        return turn <= 0.5 ? turn * 2 : (1 - turn) * 2;
    }
}
