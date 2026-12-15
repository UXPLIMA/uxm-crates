package com.uxplima.crates.domain.crate;

import java.util.Objects;

public record WorldPosition(String world, int x, int y, int z) {

    public WorldPosition {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("a position must name a world");
        }
    }

    public static WorldPosition parse(String written) {
        Objects.requireNonNull(written, "written");
        String[] parts = written.split(",", -1);
        if (parts.length != 4) {
            throw new IllegalArgumentException("a position is written as world,x,y,z, got: " + written);
        }
        try {
            return new WorldPosition(
                    parts[0].trim(),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()),
                    Integer.parseInt(parts[3].trim()));
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException("a position holds three whole numbers, got: " + written, notANumber);
        }
    }

    public String written() {
        return world + "," + x + "," + y + "," + z;
    }
}
