-- The whole schema of uxmCrates, in one migration.
--
-- Every instant is stored as milliseconds since the epoch and never as a date type. A date
-- column is read back through the session time zone of whichever driver is in use, and a
-- server that moves time zone would hand out a free opening or hold one back.
--
-- Every id column is the id an operator wrote in a file. Nothing keys off a display name.
--
-- No column is auto incremented. SQLite and MySQL spell that differently, and one schema that
-- both accept is worth more than a generated key: the two tables that need an id generate a
-- random one in Java and retry on the collision that will not happen.

-- The virtual key balance. A player who holds no key of a kind has no row.
CREATE TABLE IF NOT EXISTS {prefix}key_balance (
    player_id VARCHAR(36) NOT NULL,
    key_id    VARCHAR(48) NOT NULL,
    amount    INT         NOT NULL,
    PRIMARY KEY (player_id, key_id)
);

-- Every movement of every virtual key: who, what, how many, from where and when.
--
-- The amount is signed, so the rows of one player sum to their balance. A test asserts that,
-- and it is the property that makes the table worth keeping: a competitor shipped an exploit
-- that minted keys, and no product in this market could answer a question about it afterwards.
CREATE TABLE IF NOT EXISTS {prefix}key_ledger (
    id        BIGINT       NOT NULL,
    player_id VARCHAR(36)  NOT NULL,
    key_id    VARCHAR(48)  NOT NULL,
    amount    INT          NOT NULL,
    movement  VARCHAR(16)  NOT NULL,
    source    VARCHAR(128) NOT NULL,
    at_millis BIGINT       NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX {prefix}key_ledger_player ON {prefix}key_ledger (player_id, at_millis);

-- A reward that was decided and has not reached the player yet. A full inventory never
-- destroys a reward: it lands here, and the player claims it.
CREATE TABLE IF NOT EXISTS {prefix}pending (
    id           BIGINT       NOT NULL,
    player_id    VARCHAR(36)  NOT NULL,
    crate_id     VARCHAR(48)  NOT NULL,
    reward_id    VARCHAR(48)  NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    decided_at   BIGINT       NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX {prefix}pending_player ON {prefix}pending (player_id, decided_at);

-- The items of one pending reward, exactly as they were decided. They are carried here rather
-- than looked up again from the crate file, because an operator who edits a reward while a
-- player is offline must not change what that player already won.
CREATE TABLE IF NOT EXISTS {prefix}pending_item (
    pending_id   BIGINT       NOT NULL,
    position     INT          NOT NULL,
    material     VARCHAR(64)  NOT NULL,
    amount       INT          NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    lore         TEXT         NOT NULL,
    glow         INT          NOT NULL,
    model_data   INT          NOT NULL,
    item_model   VARCHAR(128) NOT NULL,
    PRIMARY KEY (pending_id, position)
);

-- The console lines of one pending reward.
CREATE TABLE IF NOT EXISTS {prefix}pending_command (
    pending_id BIGINT NOT NULL,
    position   INT    NOT NULL,
    line       TEXT   NOT NULL,
    PRIMARY KEY (pending_id, position)
);

-- How many times a player has opened each crate. One counter, read by the guarantees, the
-- milestones and the log, which is why turning milestones on resets nobody.
CREATE TABLE IF NOT EXISTS {prefix}opening_count (
    player_id VARCHAR(36) NOT NULL,
    crate_id  VARCHAR(48) NOT NULL,
    openings  BIGINT      NOT NULL,
    PRIMARY KEY (player_id, crate_id)
);

-- How often one player has won one reward, and when that counter started.
CREATE TABLE IF NOT EXISTS {prefix}player_win (
    player_id     VARCHAR(36) NOT NULL,
    reward_id     VARCHAR(48) NOT NULL,
    wins          INT         NOT NULL,
    counted_since BIGINT      NOT NULL,
    PRIMARY KEY (player_id, reward_id)
);

-- How often anybody has won one reward. Shared state, and the reason MySQL exists here.
CREATE TABLE IF NOT EXISTS {prefix}global_win (
    reward_id     VARCHAR(48) NOT NULL,
    wins          INT         NOT NULL,
    counted_since BIGINT      NOT NULL,
    PRIMARY KEY (reward_id)
);

-- When each player last opened each crate, which is what a cooldown is measured from.
CREATE TABLE IF NOT EXISTS {prefix}cooldown (
    player_id VARCHAR(36) NOT NULL,
    crate_id  VARCHAR(48) NOT NULL,
    opened_at BIGINT      NOT NULL,
    PRIMARY KEY (player_id, crate_id)
);

-- The rerolls an operator granted, on top of the ones a rank carries.
CREATE TABLE IF NOT EXISTS {prefix}reroll (
    player_id VARCHAR(36) NOT NULL,
    amount    INT         NOT NULL,
    PRIMARY KEY (player_id)
);

-- Which milestones a player has taken, so nothing is handed over twice.
CREATE TABLE IF NOT EXISTS {prefix}milestone (
    player_id VARCHAR(36) NOT NULL,
    crate_id  VARCHAR(48) NOT NULL,
    openings  INT         NOT NULL,
    PRIMARY KEY (player_id, crate_id, openings)
);

-- Every win, with the probability that reward had at the moment it was won.
--
-- That last column is the only thing that answers the accusation a monetised crate attracts,
-- and no product in this market has it.
CREATE TABLE IF NOT EXISTS {prefix}log (
    id        BIGINT      NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    crate_id  VARCHAR(48) NOT NULL,
    reward_id VARCHAR(48) NOT NULL,
    chance    DOUBLE PRECISION NOT NULL,
    at_millis BIGINT      NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX {prefix}log_player ON {prefix}log (player_id, at_millis);
CREATE INDEX {prefix}log_crate ON {prefix}log (crate_id, at_millis);
CREATE INDEX {prefix}log_reward ON {prefix}log (reward_id, at_millis);
