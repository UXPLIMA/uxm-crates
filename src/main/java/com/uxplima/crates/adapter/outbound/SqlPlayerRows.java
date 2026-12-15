package com.uxplima.crates.adapter.outbound;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.application.port.PlayerActivity;
import com.uxplima.crates.application.port.PurgeStore;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sql.TxSql;

public final class SqlPlayerRows implements PlayerActivity, PurgeStore {

    private final StorageSettings storage;

    private final List<String> tables;

    private final String selectQuietSql;

    private final String countPendingSql;

    private final Database database;

    public SqlPlayerRows(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.tables = List.of(
                storage.table("key_balance"),
                storage.table("key_ledger"),
                storage.table("opening_count"),
                storage.table("player_win"),
                storage.table("cooldown"),
                storage.table("reroll"),
                storage.table("milestone"),
                storage.table("milestone_all"),
                storage.table("board"),
                storage.table("name"),
                storage.table("seen"));
        this.selectQuietSql = "SELECT player_id FROM " + storage.table("seen")
                + " WHERE at_millis < ? ORDER BY at_millis ASC LIMIT ?";
        this.countPendingSql = "SELECT COUNT(*) AS held FROM " + storage.table("pending") + " WHERE player_id = ?";
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public void seen(UUID player, Instant at) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(at, "at");
        String upsert = database.dialect()
                .upsert(storage.table("seen"), List.of("player_id"), List.of("player_id", "at_millis"));
        database.inTransaction(sql -> sql.update(upsert, statement -> {
            statement.setString(1, player.toString());
            statement.setLong(2, at.toEpochMilli());
        }));
    }

    @Override
    public List<UUID> notSeenSince(Instant cutoff, int limit) {
        Objects.requireNonNull(cutoff, "cutoff");
        if (limit < 1) {
            return List.of();
        }
        return database.transaction(sql -> sql.query(
                selectQuietSql,
                statement -> {
                    statement.setLong(1, cutoff.toEpochMilli());
                    statement.setInt(2, limit);
                },
                SqlPlayerRows::toPlayer));
    }

    @Override
    public List<UUID> forgettable(List<UUID> candidates) {
        Objects.requireNonNull(candidates, "candidates");
        if (candidates.isEmpty()) {
            return List.of();
        }
        return database.transaction(sql -> {
            List<UUID> keep = new ArrayList<>(candidates.size());
            for (UUID player : candidates) {
                int held = sql.queryFirst(
                                countPendingSql,
                                statement -> statement.setString(1, player.toString()),
                                row -> row.getInt("held"))
                        .orElse(0);
                if (held == 0) {
                    keep.add(player);
                }
            }
            return List.copyOf(keep);
        });
    }

    @Override
    public int forget(List<UUID> players) {
        Objects.requireNonNull(players, "players");
        if (players.isEmpty()) {
            return 0;
        }
        return database.transaction(sql -> {
            int rows = 0;
            for (UUID player : players) {
                rows += forgetOne(sql, player);
            }
            return rows;
        });
    }

    private int forgetOne(TxSql sql, UUID player) {
        int rows = 0;
        for (String table : tables) {
            rows += sql.update(
                    "DELETE FROM " + table + " WHERE player_id = ?",
                    statement -> statement.setString(1, player.toString()));
        }
        return rows;
    }

    private static UUID toPlayer(ResultSet row) throws SQLException {
        return UUID.fromString(row.getString("player_id"));
    }
}
