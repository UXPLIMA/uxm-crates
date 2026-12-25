package com.uxplima.crates.adapter.outbound;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.crates.application.message.Keys;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck storage(BooleanSupplier answers, Supplier<String> where) {
        return check(
                "storage",
                () -> answers.getAsBoolean()
                        ? HealthResult.ok(Keys.DOCTOR_STORAGE_ANSWERED, "where", where.get())
                        : HealthResult.fail(Keys.DOCTOR_STORAGE_SILENT));
    }

    public static HealthCheck content(IntSupplier crates, IntSupplier refused) {
        return check("content", () -> {
            int read = crates.getAsInt();
            int problems = refused.getAsInt();
            if (read == 0) {
                return HealthResult.fail(Keys.DOCTOR_CONTENT_NONE);
            }
            return problems == 0
                    ? HealthResult.ok(Keys.DOCTOR_CONTENT_READ, "read", read)
                    : HealthResult.warn(Keys.DOCTOR_CONTENT_REFUSED, "read", read, "problems", problems);
        });
    }

    public static HealthCheck currencies(Supplier<List<String>> answering, Supplier<List<String>> absent) {
        return check("currencies", () -> {
            List<String> found = answering.get();
            List<String> missing = absent.get();
            if (found.isEmpty()) {
                return missing.isEmpty()
                        ? HealthResult.warn(Keys.DOCTOR_CURRENCIES_NONE)
                        : HealthResult.warn(Keys.DOCTOR_CURRENCIES_NONE_MISSING, "missing", String.join(", ", missing));
            }
            String here = String.join(", ", found);
            return missing.isEmpty()
                    ? HealthResult.ok(Keys.DOCTOR_CURRENCIES_FOUND, "found", here)
                    : HealthResult.ok(
                            Keys.DOCTOR_CURRENCIES_FOUND_MISSING, "found", here, "missing", String.join(", ", missing));
        });
    }

    public static HealthCheck claims(BooleanSupplier installed) {
        return check(
                "claims",
                () -> installed.getAsBoolean()
                        ? HealthResult.ok(Keys.DOCTOR_CLAIMS_PRESENT)
                        : HealthResult.ok(Keys.DOCTOR_CLAIMS_ABSENT));
    }

    public static HealthCheck windows(java.util.function.IntSupplier read) {
        return check("windows", () -> {
            int count = read.getAsInt();
            return count == 0
                    ? HealthResult.fail(Keys.DOCTOR_WINDOWS_NONE)
                    : HealthResult.ok(Keys.DOCTOR_WINDOWS_READ, "count", count);
        });
    }

    public static HealthCheck placeholders(java.util.function.BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok(Keys.DOCTOR_PLACEHOLDERS_PUBLISHED)
                        : HealthResult.warn(Keys.DOCTOR_PLACEHOLDERS_ABSENT));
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
