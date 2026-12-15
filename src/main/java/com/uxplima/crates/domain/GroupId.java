package com.uxplima.crates.domain;

public record GroupId(String value) {

    public GroupId {
        value = Identifiers.check("group id", value);
    }

    @Override
    public String toString() {
        return value;
    }
}
