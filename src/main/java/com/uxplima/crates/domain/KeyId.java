package com.uxplima.crates.domain;

public record KeyId(String value) {

    public KeyId {
        value = Identifiers.check("key id", value);
    }

    @Override
    public String toString() {
        return value;
    }
}
