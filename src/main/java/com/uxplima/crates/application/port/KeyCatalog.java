package com.uxplima.crates.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyDefinition;

public interface KeyCatalog {

    Optional<KeyDefinition> find(KeyId id);

    List<KeyDefinition> all();
}
