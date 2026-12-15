package com.uxplima.crates.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Identifiers {

    public static final int MAX_LENGTH = 48;

    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9_-]{1," + MAX_LENGTH + "}$");

    private Identifiers() {}

    public static String check(String kind, String value) {
        if (value == null) {
            throw new IllegalArgumentException(kind + " must not be null");
        }
        if (!accepts(value)) {
            throw new IllegalArgumentException(kind + " must match " + ALLOWED.pattern() + ", got: " + value);
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean accepts(String value) {
        return value != null
                && ALLOWED.matcher(value.trim().toLowerCase(Locale.ROOT)).matches();
    }
}
