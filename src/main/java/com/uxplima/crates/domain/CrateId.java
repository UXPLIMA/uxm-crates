package com.uxplima.crates.domain;

public record CrateId(String value) {

    public CrateId {
        value = Identifiers.check("crate id", value);
    }

    @Override
    public String toString() {
        return value;
    }
}
