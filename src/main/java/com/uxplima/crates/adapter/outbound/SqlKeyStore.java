package com.uxplima.crates.adapter.outbound;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.crates.application.port.KeyBalances;
import com.uxplima.crates.application.port.KeyLedger;
import com.uxplima.crates.domain.KeyId;
import com.uxplima.crates.domain.key.KeyLedgerEntry;
import com.uxplima.crates.domain.key.KeyMovement;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlKeyStore implements KeyBalances, KeyLedger {

    private final StorageSettings storage;
    private final String selectOneSql;
    private final String selectAllSql;
    private final String deleteSql;
    private final String deleteOldLedgerSql;
    private final String insertLedgerSql;
    private final String selectLedgerSql;
    private static final List<String> COLUMNS = List.of("player_id", "key_id", "amount");

    private final String takeSql;

    private final String deleteEmptySql;

    private final Database database;

    public SqlKeyStore(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectOneSql =
                "SELECT amount FROM " + storage.table("key_balance") + " WHERE player_id = ? AND key_id = ?";
        this.selectAllSql = "SELECT key_id, amount FROM " + storage.table("key_balance") + " WHERE player_id = ?";
        this.deleteSql = "DELETE FROM " + storage.table("key_balance") + " WHERE player_id = ? AND key_id = ?";
        this.deleteOldLedgerSql = "DELETE FROM " + storage.table("key_ledger") + " WHERE at_millis < ?";
        this.insertLedgerSql = "INSERT INTO " + storage.table("key_ledger")
                + " (id, player_id, key_id, amount, movement, source, at_millis) VALUES (?, ?, ?, ?, ?, ?, ?)";
        this.selectLedgerSql = "SELECT player_id, key_id, amount, movement, source, at_millis FROM "
                + storage.table("key_ledger") + " WHERE player_id = ? ORDER BY at_millis DESC, id DESC LIMIT ?";
        this.takeSql = "UPDATE " + storage.table("key_balance")
                + " SET amount = amount - ? WHERE player_id = ? AND key_id = ? AND amount >= ?";
        this.deleteEmptySql =
                "DELETE FROM " + storage.table("key_balance") + " WHERE player_id = ? AND key_id = ? AND amount <= 0";
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public int balance(UUID player, KeyId key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        return database.transaction(sql -> sql.queryFirst(
                        selectOneSql,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setString(2, key.value());
                        },
                        row -> row.getInt("amount"))
                .orElse(0));
    }

    @Override
    public Map<KeyId, Integer> all(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Map.Entry<KeyId, Integer>> rows = database.transaction(sql -> sql.query(
                selectAllSql, statement -> statement.setString(1, player.toString()), SqlKeyStore::toBalanceRow));
        Map<KeyId, Integer> held = new LinkedHashMap<>();
        for (Map.Entry<KeyId, Integer> row : rows) {
            held.put(row.getKey(), row.getValue());
        }
        return Map.copyOf(held);
    }

    @Override
    public int add(UUID player, KeyId key, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        String adding =
                database.dialect().upsertAdding(storage.table("key_balance"), KEY_COLUMNS, COLUMNS, List.of("amount"));
        return database.transaction(sql -> {
            sql.update(adding, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, key.value());
                statement.setInt(3, amount);
            });
            sql.update(deleteEmptySql, pair(player, key));
            return currentIn(sql, player, key);
        });
    }

    @Override
    public boolean take(UUID player, KeyId key, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        if (amount < 1) {
            return false;
        }
        return database.transaction(sql -> {
            int changed = sql.update(takeSql, statement -> {
                statement.setInt(1, amount);
                statement.setString(2, player.toString());
                statement.setString(3, key.value());
                statement.setInt(4, amount);
            });
            if (changed == 0) {
                return false;
            }
            sql.update(deleteEmptySql, pair(player, key));
            return true;
        });
    }

    private static final List<String> KEY_COLUMNS = List.of("player_id", "key_id");

    private static com.uxplima.uxmlib.storage.sql.StatementBinder pair(UUID player, KeyId key) {
        return statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, key.value());
        };
    }

    @Override
    public void set(UUID player, KeyId key, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        database.inTransaction(sql -> write(sql, player, key, Math.max(0, amount)));
    }

    @Override
    public void record(KeyLedgerEntry entry) {
        Objects.requireNonNull(entry, "entry");
        database.inTransaction(sql -> sql.update(insertLedgerSql, statement -> {
            statement.setLong(1, Ids.next());
            statement.setString(2, entry.player().toString());
            statement.setString(3, entry.key().value());
            statement.setInt(4, entry.amount());
            statement.setString(5, entry.movement().name());
            statement.setString(6, entry.source());
            statement.setLong(7, entry.at().toEpochMilli());
        }));
    }

    @Override
    public int pruneLedgerBefore(long millis) {
        return database.transaction(sql -> sql.update(deleteOldLedgerSql, statement -> statement.setLong(1, millis)));
    }

    @Override
    public List<KeyLedgerEntry> of(UUID player, int limit) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> sql.query(
                selectLedgerSql,
                statement -> {
                    statement.setString(1, player.toString());
                    statement.setInt(2, Math.max(1, limit));
                },
                SqlKeyStore::toLedgerRow));
    }

    private int currentIn(com.uxplima.uxmlib.storage.sql.TxSql sql, UUID player, KeyId key) {
        return sql.queryFirst(
                        selectOneSql,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setString(2, key.value());
                        },
                        row -> row.getInt("amount"))
                .orElse(0);
    }

    private void write(com.uxplima.uxmlib.storage.sql.TxSql sql, UUID player, KeyId key, int amount) {
        if (amount <= 0) {
            sql.update(deleteSql, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, key.value());
            });
            return;
        }
        String upsert =
                database.dialect().upsert(storage.table("key_balance"), List.of("player_id", "key_id"), COLUMNS);
        sql.update(upsert, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, key.value());
            statement.setInt(3, amount);
        });
    }

    private static Map.Entry<KeyId, Integer> toBalanceRow(ResultSet row) throws SQLException {
        return Map.entry(new KeyId(row.getString("key_id")), row.getInt("amount"));
    }

    private static KeyLedgerEntry toLedgerRow(ResultSet row) throws SQLException {
        return new KeyLedgerEntry(
                UUID.fromString(row.getString("player_id")),
                new KeyId(row.getString("key_id")),
                row.getInt("amount"),
                KeyMovement.valueOf(row.getString("movement")),
                row.getString("source"),
                Instant.ofEpochMilli(row.getLong("at_millis")));
    }
}
