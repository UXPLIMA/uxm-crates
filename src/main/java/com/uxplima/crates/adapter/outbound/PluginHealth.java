package com.uxplima.crates.adapter.outbound;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck storage(BooleanSupplier answers, Supplier<String> where) {
        return check(
                "storage",
                () -> answers.getAsBoolean()
                        ? HealthResult.ok(where.get())
                        : HealthResult.fail(
                                "the storage did not answer: no crate, key or cooldown can be read or written"));
    }

    public static HealthCheck content(IntSupplier crates, IntSupplier refused) {
        return check("content", () -> {
            int read = crates.getAsInt();
            int problems = refused.getAsInt();
            if (read == 0) {
                return HealthResult.fail("no crate was read: nothing on this server opens");
            }
            return problems == 0
                    ? HealthResult.ok(read + " crates read")
                    : HealthResult.warn(read + " crates read and " + problems + " lines were refused: see the console");
        });
    }

    public static HealthCheck currencies(Supplier<List<String>> answering, Supplier<List<String>> absent) {
        return check("currencies", () -> {
            List<String> found = answering.get();
            List<String> missing = absent.get();
            String notHere = missing.isEmpty() ? "" : "; not on this server: " + String.join(", ", missing);
            return found.isEmpty()
                    ? HealthResult.warn("no economy answered: a file that names one is refused" + notHere)
                    : HealthResult.ok(String.join(", ", found) + notHere);
        });
    }

    public static HealthCheck claims(BooleanSupplier installed) {
        return check(
                "claims",
                () -> installed.getAsBoolean()
                        ? HealthResult.ok("a claim plugin answered")
                        : HealthResult.ok("no claim plugin is installed, so the land rules do nothing"));
    }

    public static HealthCheck windows(java.util.function.IntSupplier read) {
        return check("windows", () -> {
            int count = read.getAsInt();
            return count == 0
                    ? HealthResult.fail("no window was read: nothing this plugin draws can open")
                    : HealthResult.ok(count + " read");
        });
    }

    public static HealthCheck placeholders(java.util.function.BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok("published")
                        : HealthResult.warn("PlaceholderAPI is not on this server, so our placeholders publish"
                                + " nothing: every other part of the plugin works"));
    }

    private static HealthCheck check(String name, Supplier<HealthResult> answer) {
        return new HealthCheck() {

            @Override
            public String name() {
                return name;
            }

            @Override
            public HealthResult check() {
                return answer.get();
            }
        };
    }
}
