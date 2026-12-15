package com.uxplima.crates.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.crates.adapter.outbound.EnvoyFiles;
import com.uxplima.crates.domain.envoy.Envoy;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class EnvoySuggestions implements SuggestionSource {

    public static final String KEY = "envoys";

    private final EnvoyFiles envoys;

    public EnvoySuggestions(EnvoyFiles envoys) {
        this.envoys = Objects.requireNonNull(envoys, "envoys");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String written = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Envoy envoy : envoys.all()) {
            if (envoy.id().startsWith(written)) {
                builder.suggest(envoy.id());
            }
        }
        return builder.buildFuture();
    }
}
