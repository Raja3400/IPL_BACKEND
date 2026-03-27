ALTER TABLE players
    ALTER COLUMN role DROP NOT NULL;

ALTER TABLE match_squads
    ALTER COLUMN is_playing_xi DROP NOT NULL;