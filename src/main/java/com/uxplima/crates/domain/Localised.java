package com.uxplima.crates.domain;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public record Localised(Map<Locale, String> byLocale, String plain) {

    public Localised {
        Objects.requireNonNull(byLocale, "byLocale");
        Objects.requireNonNull(plain, "plain");
        byLocale = Map.copyOf(byLocale);
    }

    public static Localised of(String value) {
        return new Localised(Map.of(), value);
    }

    public boolean writes(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        return byLocale.containsKey(locale) || byLocale.containsKey(Locale.forLanguageTag(locale.getLanguage()));
    }

    public String in(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        String exact = byLocale.get(locale);
        if (exact != null) {
            return exact;
        }
        String language = byLocale.get(Locale.forLanguageTag(locale.getLanguage()));
        return language != null ? language : plain;
    }
}
