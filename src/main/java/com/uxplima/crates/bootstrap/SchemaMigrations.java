package com.uxplima.crates.bootstrap;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.storage.migration.MigrationResources;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SchemaMigrations {

    public static final String FOLDER = "db/migration";

    private SchemaMigrations() {}

    public static int apply(Database database, StorageSettings storage, ClassLoader loader) {
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(loader, "loader");
        List<Migration> migrations = MigrationResources.load(loader, FOLDER);
        if (migrations.isEmpty()) {
            throw new IllegalStateException("This jar carries no schema under " + FOLDER
                    + ". It was built or shaded wrongly, and it must not run: the first write would fail.");
        }
        return storage.migrate(database, migrations, "pending");
    }
}
