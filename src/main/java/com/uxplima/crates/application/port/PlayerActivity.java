package com.uxplima.crates.application.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PlayerActivity {

    void seen(UUID player, Instant at);

    List<UUID> notSeenSince(Instant cutoff, int limit);
}
