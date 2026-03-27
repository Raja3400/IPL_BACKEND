ALTER TABLE tournaments ADD COLUMN external_series_id VARCHAR(128);
ALTER TABLE teams ADD COLUMN external_team_id VARCHAR(128);
ALTER TABLE players ADD COLUMN external_player_id VARCHAR(128);
ALTER TABLE matches ADD COLUMN external_match_id VARCHAR(128);

CREATE UNIQUE INDEX idx_tournaments_external_series_id ON tournaments(external_series_id);
CREATE UNIQUE INDEX idx_teams_external_team_id ON teams(external_team_id);
CREATE UNIQUE INDEX idx_players_external_player_id ON players(external_player_id);
CREATE UNIQUE INDEX idx_matches_external_match_id ON matches(external_match_id);
