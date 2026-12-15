package com.uxplima.crates.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.crates.domain.animation.LaneMode;
import com.uxplima.crates.domain.animation.WindowDecor;
import com.uxplima.crates.domain.animation.WindowDesign;
import com.uxplima.crates.domain.animation.WindowLane;
import org.spongepowered.configurate.ConfigurationNode;

final class WindowFiles {

    private static final int DEFAULT_ROWS = 3;

    private WindowFiles() {}

    static WindowDesign read(ConfigurationNode node) {
        List<WindowDecor> decor = new ArrayList<>();
        for (ConfigurationNode pane : node.node("decor").childrenList()) {
            decor.add(new WindowDecor(pane.node("material").getString(""), slots(pane.node("slots"))));
        }
        List<WindowLane> lanes = new ArrayList<>();
        for (ConfigurationNode lane : node.node("lanes").childrenList()) {
            lanes.add(lane(lane));
        }
        return new WindowDesign(node.node("rows").getInt(DEFAULT_ROWS), decor, lanes);
    }

    private static WindowLane lane(ConfigurationNode node) {
        String mode = node.node("mode").getString("scroll");
        ConfigurationNode win = node.node("win-slot");
        ConfigurationNode end = node.node("end-ms");
        return new WindowLane(
                slots(node.node("slots")),
                LaneMode.named(mode)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "the mode \"" + mode + "\" is not scroll, each, same or random")),
                RewardFiles.strings(node.node("faces")),
                win.virtual() ? OptionalInt.empty() : OptionalInt.of(win.getInt()),
                Duration.ofMillis(Math.max(0, node.node("start-ms").getLong(0))),
                end.virtual() ? Optional.empty() : Optional.of(Duration.ofMillis(end.getLong())),
                node.node("easing").getString(""));
    }

    static List<Integer> slots(ConfigurationNode node) {
        List<Integer> slots = new ArrayList<>();
        for (ConfigurationNode entry : node.childrenList()) {
            String written = entry.getString("").trim();
            int dash = written.indexOf('-', 1);
            if (dash < 0) {
                slots.add(number(written));
                continue;
            }
            int from = number(written.substring(0, dash).trim());
            int to = number(written.substring(dash + 1).trim());
            int step = from <= to ? 1 : -1;
            for (int slot = from; slot != to + step; slot += step) {
                slots.add(slot);
            }
        }
        return List.copyOf(slots);
    }

    private static int number(String written) {
        try {
            return Integer.parseInt(written);
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException(
                    "the slot \"" + written + "\" is not a number or a range such as 9-17", notANumber);
        }
    }
}
