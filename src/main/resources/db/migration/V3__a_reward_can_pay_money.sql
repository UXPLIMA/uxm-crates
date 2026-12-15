-- A reward can pay money.
--
-- A reward could give items and run commands and nothing else. Money is the obvious thing a
-- crate wants to give, and the only way to write it was a console command against whichever
-- economy plugin the server happened to have: an operator learning a second product's syntax
-- to use ours, and a line that silently does nothing where that plugin is absent.
--
-- It rides on a table of its own beside the items and the commands, for the same reason they
-- do: an operator can read what a player is owed with one query, and a row is written in the
-- same transaction as the rest so a half written win cannot exist.
--
-- The amount is text rather than a float. Money is counted in decimal and a double is not:
-- 0.1 + 0.2 is a bug report, and an economy that deals in fractions of a coin would find it.
CREATE TABLE IF NOT EXISTS {prefix}pending_money (
    pending_id BIGINT      NOT NULL,
    position   INT         NOT NULL,
    backend    VARCHAR(64) NOT NULL,
    amount     VARCHAR(64) NOT NULL,
    PRIMARY KEY (pending_id, position)
);
