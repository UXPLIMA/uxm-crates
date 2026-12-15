package com.uxplima.crates.application.port;

import java.util.List;
import java.util.UUID;

public interface PurgeStore {

    List<UUID> forgettable(List<UUID> candidates);

    int forget(List<UUID> players);
}
