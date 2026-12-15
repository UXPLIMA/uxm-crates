package com.uxplima.crates.adapter.outbound;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.crates.application.port.PendingRewards;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.reward.MoneyGrant;
import com.uxplima.crates.domain.reward.PendingReward;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sql.TxSql;
import org.jspecify.annotations.Nullable;

public final class SqlPendingRewards implements PendingRewards {

    private static final String LORE_SEPARATOR = "\n";

    private final String insertSql;
    private final String insertItemSql;
    private final String insertCommandSql;

    private final String insertMoneySql;

    private final String selectSql;
    private final String selectOneSql;
    private final String countSql;
    private final String selectItemsSql;
    private final String selectCommandsSql;
    private final String selectMoneySql;
    private final String deleteSql;
    private final String deleteItemsSql;
    private final String deleteCommandsSql;
    private final String deleteMoneySql;

    private final Database database;

    public SqlPendingRewards(Database database, StorageSettings storage) {
        Objects.requireNonNull(storage, "storage");
        this.insertSql = "INSERT INTO " + storage.table("pending")
                + " (id, player_id, crate_id, reward_id, display_name, decided_at) VALUES (?, ?, ?, ?, ?, ?)";
        this.insertItemSql = "INSERT INTO " + storage.table("pending_item")
                + " (pending_id, position, material, amount, display_name, lore, glow, model_data, item_model,"
                + " written)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        this.insertCommandSql =
                "INSERT INTO " + storage.table("pending_command") + " (pending_id, position, line) VALUES (?, ?, ?)";
        this.insertMoneySql = "INSERT INTO " + storage.table("pending_money")
                + " (pending_id, position, backend, amount) VALUES (?, ?, ?, ?)";
        this.selectSql = "SELECT id, player_id, crate_id, reward_id, display_name, decided_at FROM "
                + storage.table("pending") + " WHERE player_id = ? ORDER BY decided_at ASC, id ASC";
        this.selectOneSql = "SELECT id, player_id, crate_id, reward_id, display_name, decided_at FROM "
                + storage.table("pending") + " WHERE player_id = ? AND id = ?";
        this.countSql = "SELECT COUNT(*) AS rows_found FROM " + storage.table("pending") + " WHERE player_id = ?";
        this.selectItemsSql =
                "SELECT material, amount, display_name, lore, glow, model_data," + " item_model, written FROM "
                        + storage.table("pending_item") + " WHERE pending_id = ? ORDER BY position ASC";
        this.selectCommandsSql =
                "SELECT line FROM " + storage.table("pending_command") + " WHERE pending_id = ? ORDER BY position ASC";
        this.selectMoneySql = "SELECT backend, amount FROM " + storage.table("pending_money")
                + " WHERE pending_id = ? ORDER BY position ASC";
        this.deleteSql = "DELETE FROM " + storage.table("pending") + " WHERE player_id = ? AND id = ?";
        this.deleteItemsSql = "DELETE FROM " + storage.table("pending_item") + " WHERE pending_id = ?";
        this.deleteCommandsSql = "DELETE FROM " + storage.table("pending_command") + " WHERE pending_id = ?";
        this.deleteMoneySql = "DELETE FROM " + storage.table("pending_money") + " WHERE pending_id = ?";
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public PendingReward add(PendingReward reward) {
        Objects.requireNonNull(reward, "reward");
        long id = Ids.next();
        PendingReward saved = reward.withId(id);
        database.inTransaction(sql -> {
            sql.update(insertSql, statement -> {
                statement.setLong(1, id);
                statement.setString(2, saved.player().toString());
                statement.setString(3, saved.crate().map(CrateId::value).orElse(""));
                statement.setString(4, saved.reward().map(RewardId::value).orElse(""));
                statement.setString(5, saved.name().plain());
                statement.setLong(6, saved.decidedAt().toEpochMilli());
            });
            writeItems(sql, id, saved.items());
            writeCommands(sql, id, saved.commands());
            writeMoney(sql, id, saved.money());
        });
        return saved;
    }

    @Override
    public List<PendingReward> of(UUID player) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> {
            List<Row> rows = sql.query(selectSql, statement -> statement.setString(1, player.toString()), Row::read);
            List<PendingReward> found = new ArrayList<>(rows.size());
            for (Row row : rows) {
                found.add(row.toReward(itemsOf(sql, row.id()), commandsOf(sql, row.id()), moneyOf(sql, row.id())));
            }
            return List.copyOf(found);
        });
    }

    @Override
    public int count(UUID player) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> sql.queryFirst(
                        countSql,
                        statement -> statement.setString(1, player.toString()),
                        row -> row.getInt("rows_found"))
                .orElse(0));
    }

    @Override
    public Optional<PendingReward> find(UUID player, long id) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> sql.queryFirst(
                        selectOneSql,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setLong(2, id);
                        },
                        Row::read)
                .map(row -> row.toReward(itemsOf(sql, id), commandsOf(sql, id), moneyOf(sql, id))));
    }

    @Override
    public boolean remove(UUID player, long id) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> {
            int removed = sql.update(deleteSql, statement -> {
                statement.setString(1, player.toString());
                statement.setLong(2, id);
            });
            if (removed > 0) {
                sql.update(deleteItemsSql, statement -> statement.setLong(1, id));
                sql.update(deleteCommandsSql, statement -> statement.setLong(1, id));
                sql.update(deleteMoneySql, statement -> statement.setLong(1, id));
            }
            return removed > 0;
        });
    }

    @Override
    public void reduce(UUID player, long id, List<ItemSpec> remaining) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(remaining, "remaining");
        database.inTransaction(sql -> {
            sql.update(deleteItemsSql, statement -> statement.setLong(1, id));
            writeItems(sql, id, remaining);
        });
    }

    private void writeItems(TxSql sql, long id, List<ItemSpec> items) {
        for (int position = 0; position < items.size(); position++) {
            ItemSpec item = items.get(position);
            int at = position;
            sql.update(insertItemSql, statement -> {
                statement.setLong(1, id);
                statement.setInt(2, at);
                statement.setString(3, item.material());
                statement.setInt(4, item.amount());
                statement.setString(5, item.name().map(Localised::plain).orElse(""));
                statement.setString(
                        6,
                        String.join(
                                LORE_SEPARATOR,
                                item.lore().stream().map(Localised::plain).toList()));
                statement.setInt(7, item.glow() ? 1 : 0);
                statement.setInt(8, item.customModelData().orElse(0));
                statement.setString(9, item.itemModel().orElse(""));
                statement.setString(10, item.written().orElse(""));
            });
        }
    }

    private void writeCommands(TxSql sql, long id, List<String> commands) {
        for (int position = 0; position < commands.size(); position++) {
            int at = position;
            String line = commands.get(position);
            sql.update(insertCommandSql, statement -> {
                statement.setLong(1, id);
                statement.setInt(2, at);
                statement.setString(3, line);
            });
        }
    }

    private void writeMoney(TxSql sql, long id, List<MoneyGrant> money) {
        for (int position = 0; position < money.size(); position++) {
            int at = position;
            MoneyGrant paid = money.get(position);
            sql.update(insertMoneySql, statement -> {
                statement.setLong(1, id);
                statement.setInt(2, at);
                statement.setString(3, paid.backend());
                statement.setString(4, paid.amount().toPlainString());
            });
        }
    }

    private List<MoneyGrant> moneyOf(TxSql sql, long id) {
        return sql.query(
                selectMoneySql,
                statement -> statement.setLong(1, id),
                row -> new MoneyGrant(row.getString("backend"), new java.math.BigDecimal(row.getString("amount"))));
    }

    private List<ItemSpec> itemsOf(TxSql sql, long id) {
        return sql.query(selectItemsSql, statement -> statement.setLong(1, id), SqlPendingRewards::toItem);
    }

    private List<String> commandsOf(TxSql sql, long id) {
        return sql.query(selectCommandsSql, statement -> statement.setLong(1, id), row -> row.getString("line"));
    }

    private static ItemSpec toItem(ResultSet row) throws SQLException {
        String name = row.getString("display_name");
        String lore = row.getString("lore");
        String itemModel = row.getString("item_model");
        @Nullable String written = row.getString("written");
        int modelData = row.getInt("model_data");
        return new ItemSpec(
                row.getString("material"),
                row.getInt("amount"),
                name.isEmpty() ? Optional.empty() : Optional.of(Localised.of(name)),
                lore.isEmpty()
                        ? List.of()
                        : List.of(lore.split(LORE_SEPARATOR, -1)).stream()
                                .map(Localised::of)
                                .toList(),
                row.getInt("glow") == 1,
                modelData == 0 ? Optional.empty() : Optional.of(modelData),
                itemModel.isEmpty() ? Optional.empty() : Optional.of(itemModel),
                written == null || written.isEmpty() ? Optional.empty() : Optional.of(written));
    }

    private record Row(long id, UUID player, String crate, String reward, String name, Instant decidedAt) {

        static Row read(ResultSet row) throws SQLException {
            return new Row(
                    row.getLong("id"),
                    UUID.fromString(row.getString("player_id")),
                    row.getString("crate_id"),
                    row.getString("reward_id"),
                    row.getString("display_name"),
                    Instant.ofEpochMilli(row.getLong("decided_at")));
        }

        PendingReward toReward(List<ItemSpec> items, List<String> commands, List<MoneyGrant> money) {
            return new PendingReward(
                    id,
                    player,
                    crate.isEmpty() ? Optional.empty() : Optional.of(new CrateId(crate)),
                    reward.isEmpty() ? Optional.empty() : Optional.of(new RewardId(reward)),
                    Localised.of(name),
                    items,
                    commands,
                    money,
                    decidedAt);
        }
    }
}
