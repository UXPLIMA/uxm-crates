-- The claims of the milestone ladder that counts every crate.
--
-- Feature 49 asks for milestones "per crate and across every crate". The per crate ladder claims
-- into {prefix}milestone, keyed by (player, crate, openings). An across ladder has no crate to
-- put in that key.
--
-- This is a table rather than a reserved crate id in that one, and rather than a new column in it.
-- Identifiers accepts any [a-z0-9_-] of one to forty eight characters, so every reserved value is
-- also a legal crate file name: the day an operator wrote crates/all.conf, their crate's claims and
-- the across ladder's would be the same rows, and one of them would be handed over twice or not at
-- all. A second two column table cannot collide with a file name at all.
--
-- It is also why nothing here touches {prefix}milestone. A server that has already run keeps every
-- claim it wrote and every opening it counted: the across ladder reads the counts that are already
-- there, so a player who opened four hundred crates last year is at four hundred the moment the
-- operator writes the first across milestone.
CREATE TABLE IF NOT EXISTS {prefix}milestone_all (
    player_id VARCHAR(36) NOT NULL,
    openings  INT         NOT NULL,
    PRIMARY KEY (player_id, openings)
);
