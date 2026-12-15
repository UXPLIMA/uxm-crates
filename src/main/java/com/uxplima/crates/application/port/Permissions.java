package com.uxplima.crates.application.port;

import java.util.UUID;

public interface Permissions {

    boolean has(UUID player, String node);
}
