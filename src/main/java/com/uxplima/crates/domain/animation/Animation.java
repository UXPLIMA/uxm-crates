package com.uxplima.crates.domain.animation;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Animation(
        String id,
        Reveal reveal,
        Duration duration,
        Duration framePeriod,
        String easing,
        List<String> decoyMaterials,
        String tickSound,
        String revealSound,
        Reveal bedrockFallback,
        double spread,
        double rise,
        Optional<Path3> path,
        Optional<WindowDesign> window) {

    public Animation(
            String id,
            Reveal reveal,
            Duration duration,
            Duration framePeriod,
            String easing,
            List<String> decoyMaterials,
            String tickSound,
            String revealSound,
            Reveal bedrockFallback,
            double spread,
            double rise,
            Optional<Path3> path) {
        this(
                id,
                reveal,
                duration,
                framePeriod,
                easing,
                decoyMaterials,
                tickSound,
                revealSound,
                bedrockFallback,
                spread,
                rise,
                path,
                Optional.empty());
    }

    public Animation(
            String id,
            Reveal reveal,
            Duration duration,
            Duration framePeriod,
            String easing,
            List<String> decoyMaterials,
            String tickSound,
            String revealSound,
            Reveal bedrockFallback,
            double spread,
            double rise) {
        this(
                id,
                reveal,
                duration,
                framePeriod,
                easing,
                decoyMaterials,
                tickSound,
                revealSound,
                bedrockFallback,
                spread,
                rise,
                Optional.empty());
    }

    public Animation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(reveal, "reveal");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(framePeriod, "framePeriod");
        Objects.requireNonNull(easing, "easing");
        Objects.requireNonNull(decoyMaterials, "decoyMaterials");
        Objects.requireNonNull(tickSound, "tickSound");
        Objects.requireNonNull(revealSound, "revealSound");
        Objects.requireNonNull(bedrockFallback, "bedrockFallback");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(window, "window");
        decoyMaterials = List.copyOf(decoyMaterials);
        if (id.isBlank()) {
            throw new IllegalArgumentException("an animation id must not be blank");
        }
        if (duration.isNegative()) {
            throw new IllegalArgumentException("an animation runs for zero seconds or more, got: " + duration);
        }
        if (framePeriod.isNegative() || framePeriod.isZero()) {
            throw new IllegalArgumentException("an animation frame lasts longer than nothing, got: " + framePeriod);
        }
        if (!Double.isFinite(spread) || spread < 0) {
            throw new IllegalArgumentException("a spread is a finite number of zero or more, got: " + spread);
        }
        if (!Double.isFinite(rise)) {
            throw new IllegalArgumentException("a rise is a finite number, got: " + rise);
        }
        if (!bedrockFallback.isDrawnInAWindow()) {
            throw new IllegalArgumentException("animation " + id + " falls back to " + bedrockFallback
                    + ", which a Bedrock client cannot draw" + " either. A fallback is always a window reveal.");
        }
        if ((reveal == Reveal.WINDOW || bedrockFallback == Reveal.WINDOW) && window.isEmpty()) {
            throw new IllegalArgumentException(
                    "animation " + id + " plays its own window and draws none: it needs a window block");
        }
    }

    public WindowDesign windowFor(Reveal reveal, String pointer) {
        Objects.requireNonNull(reveal, "reveal");
        Objects.requireNonNull(pointer, "pointer");
        Reveal shape = reveal.isDrawnInAWindow() ? reveal : bedrockFallback;
        return switch (shape) {
            case WINDOW -> window.orElseGet(() -> WindowDesign.reel(pointer));
            case INVENTORY_TURN -> WindowDesign.turn(pointer);
            default -> WindowDesign.reel(pointer);
        };
    }

    public int frameCount() {
        long frames = duration.toMillis() / framePeriod.toMillis();
        return (int) Math.max(1, frames);
    }

    public Reveal revealFor(boolean bedrock) {
        return bedrock && !reveal.isDrawnInAWindow() ? bedrockFallback : reveal;
    }
}
