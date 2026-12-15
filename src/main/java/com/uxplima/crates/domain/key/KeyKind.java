package com.uxplima.crates.domain.key;

public enum KeyKind {
    PHYSICAL,

    VIRTUAL,

    EITHER;

    public boolean acceptsPhysical() {
        return this != VIRTUAL;
    }

    public boolean acceptsVirtual() {
        return this != PHYSICAL;
    }
}
