package com.uxplima.crates.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.crates.application.port.KeyCatalog;
import com.uxplima.crates.domain.key.KeyDefinition;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class KeySuggestions implements SuggestionSource {

    public static final String KEY = "keys";

    private final KeyCatalog keys;

    public KeySuggestions(KeyCatalog keys) {
        this.keys = Objects.requireNonNull(keys, "keys");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String written = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (KeyDefinition key : keys.all()) {
            if (key.id().value().startsWith(written)) {
                builder.suggest(key.id().value());
            }
        }
        return builder.buildFuture();
    }
}
