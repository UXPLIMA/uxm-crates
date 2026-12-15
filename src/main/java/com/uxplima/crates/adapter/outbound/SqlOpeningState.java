package com.uxplima.crates.adapter.outbound;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.crates.application.port.Cooldowns;
import com.uxplima.crates.application.port.MilestoneClaims;
import com.uxplima.crates.application.port.OpeningCounts;
import com.uxplima.crates.application.port.RerollGrants;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.milestone.MilestoneScope;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlOpeningState implements OpeningCounts, Cooldowns, MilestoneClaims, RerollGrants {

    private final StorageSettings storage;
    private final String selectCountSql;
    private final String selectCountsSql;
    private final String selectCooldownSql;
    private final String selectCooldownsSql;
    private final String deleteCooldownSql;
    private final String selectMilestoneSql;
    private final String insertMilestoneSql;
    private final String selectMilestoneAllSql;
    private final String insertMilestoneAllSql;
    private final String selectRerollSql;
    private final String takeRerollSql;

    private final String deleteEmptyRerollSql;

    private final Database database;

    public SqlOpeningState(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectCountSql =
                "SELECT openings FROM " + storage.table("opening_count") + " WHERE player_id = ? AND crate_id = ?";
        this.selectCountsSql =
                "SELECT crate_id, openings FROM " + storage.table("opening_count") + " WHERE player_id = ?";
        this.selectCooldownSql =
                "SELECT opened_at FROM " + storage.table("cooldown") + " WHERE player_id = ? AND crate_id = ?";
        this.selectCooldownsSql =
                "SELECT crate_id, opened_at FROM " + storage.table("cooldown") + " WHERE player_id = ?";
        this.deleteCooldownSql = "DELETE FROM " + storage.table("cooldown") + " WHERE player_id = ? AND crate_id = ?";
        this.selectMilestoneSql =
                "SELECT openings FROM " + storage.table("milestone") + " WHERE player_id = ? AND crate_id = ?";
        this.insertMilestoneSql =
                "INSERT INTO " + storage.table("milestone") + " (player_id, crate_id, openings) VALUES (?, ?, ?)";
        this.selectMilestoneAllSql = "SELECT openings FROM " + storage.table("milestone_all") + " WHERE player_id = ?";
        this.insertMilestoneAllSql =
                "INSERT INTO " + storage.table("milestone_all") + " (player_id, openings) VALUES (?, ?)";
        this.selectRerollSql = "SELECT amount FROM " + storage.table("reroll") + " WHERE player_id = ?";
        this.takeRerollSql =
                "UPDATE " + storage.table("reroll") + " SET amount = amount - 1 WHERE player_id = ? AND amount >= 1";
        this.deleteEmptyRerollSql = "DELETE FROM " + storage.table("reroll") + " WHERE player_id = ? AND amount <= 0";
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public long count(UUID player, CrateId crate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        return database.transaction(
                sql -> sql.queryFirst(selectCountSql, pair(player, crate.value()), row -> row.getLong("openings"))
                        .orElse(0L));
    }

    @Override
    public long total(UUID player) {
        long sum = 0;
        for (long openings : all(player).values()) {
            sum += openings;
        }
        return sum;
    }

    @Override
    public Map<CrateId, Long> all(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Map.Entry<CrateId, Long>> rows = database.transaction(sql -> sql.query(
                selectCountsSql, statement -> statement.setString(1, player.toString()), SqlOpeningState::toCountRow));
        Map<CrateId, Long> found = new LinkedHashMap<>();
        for (Map.Entry<CrateId, Long> row : rows) {
            found.put(row.getKey(), row.getValue());
        }
        return Map.copyOf(found);
    }

    @Override
    public long increase(UUID player, CrateId crate, int by) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        String adding = database.dialect()
                .upsertAdding(
                        storage.table("opening_count"),
                        List.of("player_id", "crate_id"),
                        List.of("player_id", "crate_id", "openings"),
                        List.of("openings"));
        return database.transaction(sql -> {
            sql.update(adding, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, crate.value());
                statement.setLong(3, by);
            });
            return sql.queryFirst(selectCountSql, pair(player, crate.value()), row -> row.getLong("openings"))
                    .orElse((long) by);
        });
    }

    @Override
    public Optional<Instant> lastOpening(UUID player, CrateId crate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        return database.transaction(sql -> sql.queryFirst(
                selectCooldownSql, pair(player, crate.value()), row -> Instant.ofEpochMilli(row.getLong("opened_at"))));
    }

    @Override
    public Map<CrateId, Instant> lastOpenings(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Map.Entry<CrateId, Instant>> rows = database.transaction(sql -> sql.query(
                selectCooldownsSql,
                statement -> statement.setString(1, player.toString()),
                SqlOpeningState::toCooldownRow));
        Map<CrateId, Instant> found = new LinkedHashMap<>();
        for (Map.Entry<CrateId, Instant> row : rows) {
            found.put(row.getKey(), row.getValue());
        }
        return Map.copyOf(found);
    }

    private static Map.Entry<CrateId, Instant> toCooldownRow(java.sql.ResultSet row) throws java.sql.SQLException {
        return Map.entry(new CrateId(row.getString("crate_id")), Instant.ofEpochMilli(row.getLong("opened_at")));
    }

    @Override
    public void record(UUID player, CrateId crate, Instant at) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(at, "at");
        String upsert = database.dialect()
                .upsert(
                        storage.table("cooldown"),
                        List.of("player_id", "crate_id"),
                        List.of("player_id", "crate_id", "opened_at"));
        database.inTransaction(sql -> sql.update(upsert, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, crate.value());
            statement.setLong(3, at.toEpochMilli());
        }));
    }

    @Override
    public void clear(UUID player, CrateId crate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(crate, "crate");
        database.inTransaction(sql -> sql.update(deleteCooldownSql, pair(player, crate.value())));
    }

    @Override
    public boolean claimed(UUID player, MilestoneScope scope, int openings) {
        return claimedOf(player, scope).contains(openings);
    }

    @Override
    public boolean claim(UUID player, MilestoneScope scope, int openings) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        return database.transaction(sql -> {
            if (claimedIn(sql, player, scope).contains(openings)) {
                return false;
            }
            sql.update(insertFor(scope), statement -> {
                statement.setString(1, player.toString());
                Optional<CrateId> crate = scope.crate();
                if (crate.isPresent()) {
                    statement.setString(2, crate.get().value());
                    statement.setInt(3, openings);
                } else {
                    statement.setInt(2, openings);
                }
            });
            return true;
        });
    }

    @Override
    public Set<Integer> claimedOf(UUID player, MilestoneScope scope) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        return database.transaction(sql -> claimedIn(sql, player, scope));
    }

    @Override
    public int of(UUID player) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> sql.queryFirst(
                        selectRerollSql,
                        statement -> statement.setString(1, player.toString()),
                        row -> row.getInt("amount"))
                .orElse(0));
    }

    @Override
    public int add(UUID player, int amount) {
        Objects.requireNonNull(player, "player");
        String adding = database.dialect()
                .upsertAdding(
                        storage.table("reroll"),
                        List.of("player_id"),
                        List.of("player_id", "amount"),
                        List.of("amount"));
        return database.transaction(sql -> {
            sql.update(adding, statement -> {
                statement.setString(1, player.toString());
                statement.setInt(2, amount);
            });
            sql.update(deleteEmptyRerollSql, statement -> statement.setString(1, player.toString()));
            return sql.queryFirst(
                            selectRerollSql,
                            statement -> statement.setString(1, player.toString()),
                            row -> row.getInt("amount"))
                    .orElse(0);
        });
    }

    @Override
    public boolean takeOne(UUID player) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> {
            int changed = sql.update(takeRerollSql, statement -> statement.setString(1, player.toString()));
            if (changed == 0) {
                return false;
            }
            sql.update(deleteEmptyRerollSql, statement -> statement.setString(1, player.toString()));
            return true;
        });
    }

    private Set<Integer> claimedIn(com.uxplima.uxmlib.storage.sql.TxSql sql, UUID player, MilestoneScope scope) {
        Optional<CrateId> crate = scope.crate();
        List<Integer> rows = crate.isPresent()
                ? sql.query(selectMilestoneSql, pair(player, crate.get().value()), row -> row.getInt("openings"))
                : sql.query(
                        selectMilestoneAllSql,
                        statement -> statement.setString(1, player.toString()),
                        row -> row.getInt("openings"));
        return Set.copyOf(new HashSet<>(rows));
    }

    private String insertFor(MilestoneScope scope) {
        return scope.isEveryCrate() ? insertMilestoneAllSql : insertMilestoneSql;
    }

    private static com.uxplima.uxmlib.storage.sql.StatementBinder pair(UUID player, String second) {
        return statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, second);
        };
    }

    private static Map.Entry<CrateId, Long> toCountRow(ResultSet row) throws SQLException {
        return Map.entry(new CrateId(row.getString("crate_id")), row.getLong("openings"));
    }
}
