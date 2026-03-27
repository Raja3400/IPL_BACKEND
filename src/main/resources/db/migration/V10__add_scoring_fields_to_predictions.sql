ALTER TABLE predictions ADD COLUMN points_awarded INT NOT NULL DEFAULT 0;
ALTER TABLE predictions ADD COLUMN score_breakdown_json TEXT;
ALTER TABLE predictions ADD COLUMN scored_at TIMESTAMP WITHOUT TIME ZONE NULL;
