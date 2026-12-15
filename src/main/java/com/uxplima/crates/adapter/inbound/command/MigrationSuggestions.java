package com.uxplima.crates.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.crates.adapter.outbound.migration.Migrations;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class MigrationSuggestions implements SuggestionSource {

    public static final String KEY = "migrations";

    private final Migrations migrations;

    public MigrationSuggestions(Migrations migrations) {
        this.migrations = Objects.requireNonNull(migrations, "migrations");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String written = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String name : migrations.names()) {
            if (name.startsWith(written)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    }
}
