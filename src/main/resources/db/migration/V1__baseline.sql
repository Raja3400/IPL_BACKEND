CREATE TABLE IF NOT EXISTS application_metadata (
    id BIGSERIAL PRIMARY KEY,
    metadata_key VARCHAR(100) NOT NULL UNIQUE,
    metadata_value VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO application_metadata (metadata_key, metadata_value)
SELECT 'baseline_version', 'sprint-0'
WHERE NOT EXISTS (
    SELECT 1 FROM application_metadata WHERE metadata_key = 'baseline_version'
);
