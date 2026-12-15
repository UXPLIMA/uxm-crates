-- When a player was last here.
--
-- Nothing pruned anything. Every table this plugin writes to grew forever, so a server three years
-- old carried a key balance, an opening count, a cooldown and a milestone claim for every player
-- who ever logged in once and never came back. ExcellentCrates has had a purge with a day count
-- since long before this.
--
-- A purge needs one fact nothing recorded: when a player was last seen. It is written on join and
-- on quit, it is one row per player, and it is the only thing a purge reads to decide.
CREATE TABLE IF NOT EXISTS {prefix}seen (
    player_id VARCHAR(36) NOT NULL,
    at_millis BIGINT      NOT NULL,
    PRIMARY KEY (player_id)
);

CREATE INDEX {prefix}seen_at ON {prefix}seen (at_millis);
