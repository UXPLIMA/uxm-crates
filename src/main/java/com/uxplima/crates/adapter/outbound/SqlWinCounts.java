package com.uxplima.crates.adapter.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.crates.application.port.WinCounts;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sql.TxSql;

public final class SqlWinCounts implements WinCounts {

    private final StorageSettings storage;
    private final String selectPlayerSql;
    private final String selectGlobalSql;
    private final String selectPlayerRewardsSql;
    private final String deletePlayerSql;
    private final String deleteGlobalSql;

    private final String lowerPlayerSql;
    private final String lowerGlobalSql;

    private final Database database;

    public SqlWinCounts(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectPlayerSql = "SELECT wins, counted_since FROM " + storage.table("player_win")
                + " WHERE player_id = ? AND reward_id = ?";
        this.selectGlobalSql =
                "SELECT wins, counted_since FROM " + storage.table("global_win") + " WHERE reward_id = ?";
        this.selectPlayerRewardsSql =
                "SELECT reward_id FROM " + storage.table("player_win") + " WHERE player_id = ? AND wins > 0";
        this.deletePlayerSql = "DELETE FROM " + storage.table("player_win") + " WHERE player_id = ? AND reward_id = ?";
        this.deleteGlobalSql = "DELETE FROM " + storage.table("global_win") + " WHERE reward_id = ?";
        this.lowerPlayerSql = "UPDATE " + storage.table("player_win")
                + " SET wins = wins - 1 WHERE player_id = ? AND reward_id = ? AND wins > 0";
        this.lowerGlobalSql =
                "UPDATE " + storage.table("global_win") + " SET wins = wins - 1 WHERE reward_id = ? AND wins > 0";
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public int playerWins(UUID player, RewardId reward) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(reward, "reward");
        return database.transaction(sql -> sql.queryFirst(
                        selectPlayerSql,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setString(2, reward.value());
                        },
                        row -> row.getInt("wins"))
                .orElse(0));
    }

    @Override
    public int globalWins(RewardId reward) {
        Objects.requireNonNull(reward, "reward");
        return database.transaction(sql -> sql.queryFirst(
                        selectGlobalSql, statement -> statement.setString(1, reward.value()), row -> row.getInt("wins"))
                .orElse(0));
    }

    @Override
    public Instant playerCountedSince(UUID player, RewardId reward) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(reward, "reward");
        return database.transaction(sql -> sql.queryFirst(
                        selectPlayerSql,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setString(2, reward.value());
                        },
                        row -> Instant.ofEpochMilli(row.getLong("counted_since")))
                .orElse(Instant.EPOCH));
    }

    @Override
    public Instant globalCountedSince(RewardId reward) {
        Objects.requireNonNull(reward, "reward");
        return database.transaction(sql -> sql.queryFirst(
                        selectGlobalSql,
                        statement -> statement.setString(1, reward.value()),
                        row -> Instant.ofEpochMilli(row.getLong("counted_since")))
                .orElse(Instant.EPOCH));
    }

    @Override
    public void recordWin(UUID player, RewardId reward, Instant at) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(at, "at");
        String playerUpsert = database.dialect()
                .upsertAdding(
                        storage.table("player_win"),
                        List.of("player_id", "reward_id"),
                        List.of("player_id", "reward_id", "wins", "counted_since"),
                        List.of("wins"));
        String globalUpsert = database.dialect()
                .upsertAdding(
                        storage.table("global_win"),
                        List.of("reward_id"),
                        List.of("reward_id", "wins", "counted_since"),
                        List.of("wins"));
        database.inTransaction(sql -> {
            writePlayer(sql, playerUpsert, player, reward, at);
            writeGlobal(sql, globalUpsert, reward, at);
        });
    }

    @Override
    public void forgetWin(UUID player, RewardId reward) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(reward, "reward");
        database.inTransaction(sql -> {
            sql.update(lowerPlayerSql, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, reward.value());
            });
            sql.update(lowerGlobalSql, statement -> statement.setString(1, reward.value()));
        });
    }

    @Override
    public void resetPlayer(UUID player, RewardId reward) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(reward, "reward");
        database.inTransaction(sql -> sql.update(deletePlayerSql, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, reward.value());
        }));
    }

    @Override
    public void resetGlobal(RewardId reward) {
        Objects.requireNonNull(reward, "reward");
        database.inTransaction(sql -> sql.update(deleteGlobalSql, statement -> statement.setString(1, reward.value())));
    }

    @Override
    public Set<RewardId> countedFor(UUID player) {
        Objects.requireNonNull(player, "player");
        return Set.copyOf(database.transaction(sql -> sql.query(
                selectPlayerRewardsSql,
                statement -> statement.setString(1, player.toString()),
                row -> new RewardId(row.getString("reward_id")))));
    }

    private static void writePlayer(TxSql sql, String upsert, UUID player, RewardId reward, Instant at) {
        sql.update(upsert, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, reward.value());
            statement.setInt(3, 1);
            statement.setLong(4, at.toEpochMilli());
        });
    }

    private static void writeGlobal(TxSql sql, String upsert, RewardId reward, Instant at) {
        sql.update(upsert, statement -> {
            statement.setString(1, reward.value());
            statement.setInt(2, 1);
            statement.setLong(3, at.toEpochMilli());
        });
    }
}
