package com.uxplima.crates.application.port;

import java.util.Map;
import java.util.UUID;

import com.uxplima.crates.domain.KeyId;

public interface KeyBalances {

    int balance(UUID player, KeyId key);

    Map<KeyId, Integer> all(UUID player);

    int add(UUID player, KeyId key, int amount);

    boolean take(UUID player, KeyId key, int amount);

    void set(UUID player, KeyId key, int amount);
}
