package com.uxplima.crates.adapter.outbound.migration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

final class SourceFiles {

    private static final String SUFFIX = ".yml";

    private SourceFiles() {}

    static List<Found> crateFiles(Path folder) {
        Objects.requireNonNull(folder, "folder");
        List<Found> found = new ArrayList<>();
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> entries = Files.list(folder)) {
            for (Path entry : entries.sorted().toList()) {
                add(found, entry);
            }
        } catch (IOException unreadable) {
            return List.copyOf(found);
        }
        return List.copyOf(found);
    }

    private static void add(List<Found> found, Path entry) {
        String name = entry.getFileName().toString();
        if (Files.isRegularFile(entry) && name.endsWith(SUFFIX)) {
            found.add(new Found(name.substring(0, name.length() - SUFFIX.length()), entry));
            return;
        }
        Path nested = entry.resolve("config.yml");
        if (Files.isDirectory(entry) && Files.isRegularFile(nested)) {
            found.add(new Found(name, nested));
        }
    }

    record Found(String id, Path file) {

        Found {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(file, "file");
        }

        SourceFile read() {
            return SourceFile.of(file.toFile());
        }
    }
}
