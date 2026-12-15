package com.uxplima.crates.adapter.outbound.migration;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record MigrationReport(String plugin, int crates, int keys, List<String> notCarried) {

    public MigrationReport {
        Objects.requireNonNull(plugin, "plugin");
        notCarried = List.copyOf(notCarried);
        if (crates < 0 || keys < 0) {
            throw new IllegalArgumentException("a migration never writes a negative number of files");
        }
    }

    public static MigrationReport nothing(String plugin) {
        return new MigrationReport(plugin, 0, 0, List.of());
    }

    public boolean isEmpty() {
        return crates == 0 && keys == 0;
    }

    public MigrationReport and(List<String> notes) {
        Objects.requireNonNull(notes, "notes");
        List<String> all = new ArrayList<>(notCarried);
        all.addAll(notes);
        return new MigrationReport(plugin, crates, keys, all);
    }
}
