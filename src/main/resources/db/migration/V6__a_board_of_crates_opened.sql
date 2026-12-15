-- The board of crates opened, for every period: all time, this month, this week and today.
--
-- A row is one player's standing on one board in one window. A window is named by the moment it
-- starts, in epoch milliseconds; all time is the window that starts at zero.
CREATE TABLE IF NOT EXISTS {prefix}board (
    board_name   VARCHAR(16) NOT NULL,
    board_period VARCHAR(16) NOT NULL,
    window_start BIGINT      NOT NULL,
    player_id    VARCHAR(36) NOT NULL,
    score        BIGINT      NOT NULL,
    reached_at   BIGINT      NOT NULL,
    PRIMARY KEY (board_name, board_period, window_start, player_id)
);

-- The board sorts one window by score, and counts a window by score for the places.
CREATE INDEX {prefix}board_rank ON {prefix}board (board_name, board_period, window_start, score);

-- A purge deletes a player's rows by player.
CREATE INDEX {prefix}board_player ON {prefix}board (player_id);

-- The name a player was last let in under, so a board names a player who is away.
CREATE TABLE IF NOT EXISTS {prefix}name (
    player_id VARCHAR(36) NOT NULL,
    name      VARCHAR(32) NOT NULL,
    PRIMARY KEY (player_id)
);

-- The openings counted before the board existed are the all time board. When each happened was
-- not kept, so they all count as reached at zero and rank ahead of a later equal count.
INSERT INTO {prefix}board (board_name, board_period, window_start, player_id, score, reached_at)
    SELECT 'opened', 'alltime', 0, player_id, SUM(openings), 0 FROM {prefix}opening_count
    GROUP BY player_id HAVING SUM(openings) > 0;
