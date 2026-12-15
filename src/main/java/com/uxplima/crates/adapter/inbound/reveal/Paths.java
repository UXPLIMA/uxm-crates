package com.uxplima.crates.adapter.inbound.reveal;

import java.util.Map;
import java.util.Objects;

import com.uxplima.crates.domain.animation.Path3;
import com.uxplima.uxmlib.menu.eval.ExpressionException;
import com.uxplima.uxmlib.menu.eval.Expressions;

public final class Paths {

    private Paths() {}

    public static IdleMotion at(Path3 path, int frame, int frames, double spread, double rise) {
        Objects.requireNonNull(path, "path");
        if (frames < 1) {
            throw new IllegalArgumentException("a path has at least one frame, got: " + frames);
        }
        return along(path, Math.floorMod(frame, frames) / (double) frames, spread, rise);
    }

    public static IdleMotion along(Path3 path, double t, double spread, double rise) {
        Objects.requireNonNull(path, "path");
        Map<String, Double> scope = Map.of("t", t, "spread", spread, "rise", rise);
        return new IdleMotion(
                (float) axis(path.x(), scope), (float) axis(path.y(), scope), (float) axis(path.z(), scope));
    }

    private static double axis(String expression, Map<String, Double> scope) {
        try {
            double value = Expressions.evaluateNumber(expression, scope);
            return Double.isFinite(value) ? value : 0;
        } catch (ExpressionException refused) {
            return 0;
        }
    }
}
