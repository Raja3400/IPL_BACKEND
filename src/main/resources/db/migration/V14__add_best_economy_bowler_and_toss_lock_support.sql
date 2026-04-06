ALTER TABLE predictions
    ADD COLUMN best_economy_bowler_player_id BIGINT REFERENCES players(id);

UPDATE predictions
SET best_economy_bowler_player_id = longest_six_player_id
WHERE best_economy_bowler_player_id IS NULL
  AND longest_six_player_id IS NOT NULL;

ALTER TABLE predictions
    ALTER COLUMN best_economy_bowler_player_id SET NOT NULL;

ALTER TABLE predictions
    ALTER COLUMN predicted_toss_winner_team_id DROP NOT NULL;

ALTER TABLE match_results
    ADD COLUMN best_economy_bowler_player_id BIGINT REFERENCES players(id);

UPDATE match_results
SET best_economy_bowler_player_id = longest_six_player_id
WHERE best_economy_bowler_player_id IS NULL
  AND longest_six_player_id IS NOT NULL;
