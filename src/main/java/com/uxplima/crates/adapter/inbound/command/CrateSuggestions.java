package com.uxplima.crates.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class CrateSuggestions implements SuggestionSource {

    public static final String KEY = "crates";

    private final CrateCatalog crates;

    public CrateSuggestions(CrateCatalog crates) {
        this.crates = Objects.requireNonNull(crates, "crates");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String written = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Crate crate : crates.all()) {
            if (crate.id().value().startsWith(written)) {
                builder.suggest(crate.id().value());
            }
        }
        return builder.buildFuture();
    }
}
