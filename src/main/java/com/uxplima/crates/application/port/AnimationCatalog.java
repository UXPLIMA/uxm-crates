package com.uxplima.crates.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.crates.domain.animation.Animation;

public interface AnimationCatalog {

    Optional<Animation> find(String id);

    List<Animation> all();
}
