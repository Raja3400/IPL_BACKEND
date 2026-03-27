CREATE TABLE match_results (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id),
    actual_winner_team_id BIGINT REFERENCES teams(id),
    actual_toss_winner_team_id BIGINT REFERENCES teams(id),
    highest_run_scorer_player_id BIGINT REFERENCES players(id),
    highest_wicket_taker_player_id BIGINT REFERENCES players(id),
    most_sixes_player_id BIGINT REFERENCES players(id),
    most_fours_player_id BIGINT REFERENCES players(id),
    most_catches_player_id BIGINT REFERENCES players(id),
    man_of_match_player_id BIGINT REFERENCES players(id),
    longest_six_player_id BIGINT REFERENCES players(id),
    best_striker_player_id BIGINT REFERENCES players(id),
    actual_team1_score INT,
    actual_team2_score INT,
    result_status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_match_results_match UNIQUE (match_id),
    CONSTRAINT chk_match_results_team1_score_range CHECK (actual_team1_score IS NULL OR (actual_team1_score >= 0 AND actual_team1_score <= 350)),
    CONSTRAINT chk_match_results_team2_score_range CHECK (actual_team2_score IS NULL OR (actual_team2_score >= 0 AND actual_team2_score <= 350))
);

CREATE INDEX idx_match_results_match_id ON match_results (match_id);
