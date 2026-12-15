package com.uxplima.crates.adapter.outbound;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.application.port.OpeningLog;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.log.OpeningRecord;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlOpeningLog implements OpeningLog {

    private static final String COLUMNS = "player_id, crate_id, reward_id, chance, at_millis";
    private final StorageSettings storage;
    private final String deleteOldSql;
    private final String insertSql;

    private final Database database;

    public SqlOpeningLog(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.deleteOldSql = "DELETE FROM " + storage.table("log") + " WHERE at_millis < ?";
        this.insertSql = "INSERT INTO " + storage.table("log")
                + " (id, player_id, crate_id, reward_id, chance, at_millis) VALUES (?, ?, ?, ?, ?, ?)";
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public void record(OpeningRecord entry) {
        Objects.requireNonNull(entry, "entry");
        database.inTransaction(sql -> sql.update(insertSql, statement -> {
            statement.setLong(1, Ids.next());
            statement.setString(2, entry.player().toString());
            statement.setString(3, entry.crate().value());
            statement.setString(4, entry.reward().value());
            statement.setDouble(5, entry.chance());
            statement.setLong(6, entry.at().toEpochMilli());
        }));
    }

    @Override
    public int pruneBefore(long millis) {
        return database.transaction(sql -> sql.update(deleteOldSql, statement -> statement.setLong(1, millis)));
    }

    @Override
    public List<OpeningRecord> query(Filter filter) {
        Objects.requireNonNull(filter, "filter");
        List<String> values = valuesOf(filter);
        String sql = "SELECT " + COLUMNS + " FROM " + storage.table("log") + where(filter)
                + " ORDER BY at_millis DESC, id DESC LIMIT ? OFFSET ?";
        return database.transaction(handle -> handle.query(
                sql,
                statement -> {
                    int index = bind(statement, values);
                    statement.setInt(index, Math.max(1, filter.limit()));
                    statement.setInt(index + 1, Math.max(0, filter.offset()));
                },
                SqlOpeningLog::toRecord));
    }

    @Override
    public int count(Filter filter) {
        Objects.requireNonNull(filter, "filter");
        List<String> values = valuesOf(filter);
        String sql = "SELECT COUNT(*) AS rows_found FROM " + storage.table("log") + where(filter);
        return database.transaction(
                handle -> handle.queryFirst(sql, statement -> bind(statement, values), row -> row.getInt("rows_found"))
                        .orElse(0));
    }

    private static String where(Filter filter) {
        List<String> clauses = new ArrayList<>(3);
        if (!filter.player().isBlank()) {
            clauses.add("player_id = ?");
        }
        if (!filter.crate().isBlank()) {
            clauses.add("crate_id = ?");
        }
        if (!filter.reward().isBlank()) {
            clauses.add("reward_id = ?");
        }
        return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
    }

    private static List<String> valuesOf(Filter filter) {
        List<String> values = new ArrayList<>(3);
        if (!filter.player().isBlank()) {
            values.add(filter.player());
        }
        if (!filter.crate().isBlank()) {
            values.add(filter.crate());
        }
        if (!filter.reward().isBlank()) {
            values.add(filter.reward());
        }
        return values;
    }

    private static int bind(java.sql.PreparedStatement statement, List<String> values) throws SQLException {
        int index = 1;
        for (String value : values) {
            statement.setString(index++, value);
        }
        return index;
    }

    private static OpeningRecord toRecord(ResultSet row) throws SQLException {
        return new OpeningRecord(
                UUID.fromString(row.getString("player_id")),
                new CrateId(row.getString("crate_id")),
                new RewardId(row.getString("reward_id")),
                row.getDouble("chance"),
                Instant.ofEpochMilli(row.getLong("at_millis")));
    }
}
