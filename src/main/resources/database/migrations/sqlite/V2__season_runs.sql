CREATE TABLE IF NOT EXISTS coreteams_season_runs(
  season_id VARCHAR(64) PRIMARY KEY,
  archived_at BIGINT NOT NULL,
  actor_uuid VARCHAR(36),
  correlation_id VARCHAR(36) NOT NULL
);
INSERT OR IGNORE INTO coreteams_schema_version(version,applied_at) VALUES(2,0);
