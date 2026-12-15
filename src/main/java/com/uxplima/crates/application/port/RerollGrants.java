package com.uxplima.crates.application.port;

import java.util.UUID;

public interface RerollGrants {

    int of(UUID player);

    int add(UUID player, int amount);

    boolean takeOne(UUID player);
}
