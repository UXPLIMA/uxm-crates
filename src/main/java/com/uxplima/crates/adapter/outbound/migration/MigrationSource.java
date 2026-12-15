package com.uxplima.crates.adapter.outbound.migration;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

public interface MigrationSource {

    String id();

    String folderName();

    Read read(Path folder);

    record Read(List<CrateDraft> crates, List<KeyDraft> keys, List<String> notCarried) {

        public Read {
            crates = List.copyOf(Objects.requireNonNull(crates, "crates"));
            keys = List.copyOf(Objects.requireNonNull(keys, "keys"));
            notCarried = List.copyOf(Objects.requireNonNull(notCarried, "notCarried"));
        }

        public static Read nothing() {
            return new Read(List.of(), List.of(), List.of());
        }
    }
}
