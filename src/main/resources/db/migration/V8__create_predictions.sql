CREATE TABLE predictions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user(id),
    match_id BIGINT NOT NULL REFERENCES matches(id),
    predicted_winner_team_id BIGINT NOT NULL REFERENCES teams(id),
    predicted_toss_winner_team_id BIGINT NOT NULL REFERENCES teams(id),
    highest_run_scorer_player_id BIGINT NOT NULL REFERENCES players(id),
    highest_wicket_taker_player_id BIGINT NOT NULL REFERENCES players(id),
    most_sixes_player_id BIGINT NOT NULL REFERENCES players(id),
    most_fours_player_id BIGINT NOT NULL REFERENCES players(id),
    most_catches_player_id BIGINT NOT NULL REFERENCES players(id),
    man_of_match_player_id BIGINT NOT NULL REFERENCES players(id),
    longest_six_player_id BIGINT NOT NULL REFERENCES players(id),
    best_striker_player_id BIGINT NOT NULL REFERENCES players(id),
    predicted_team1_score INT NOT NULL,
    predicted_team2_score INT NOT NULL,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    submitted_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_predictions_user_match UNIQUE (user_id, match_id),
    CONSTRAINT chk_predictions_team1_score_range CHECK (predicted_team1_score >= 0 AND predicted_team1_score <= 300),
    CONSTRAINT chk_predictions_team2_score_range CHECK (predicted_team2_score >= 0 AND predicted_team2_score <= 300)
);

CREATE INDEX idx_predictions_user_id ON predictions (user_id);
CREATE INDEX idx_predictions_match_id ON predictions (match_id);
