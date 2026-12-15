package com.uxplima.crates.application.port;

import java.util.UUID;

import com.uxplima.crates.domain.KeyId;

public interface PhysicalKeys {

    int count(UUID player, KeyId key);

    boolean take(UUID player, KeyId key, int amount);

    int give(UUID player, KeyId key, int amount);
}
