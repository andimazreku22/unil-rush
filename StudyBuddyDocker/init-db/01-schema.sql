CREATE TABLE IF NOT EXISTS players (
    player_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    username VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL UNIQUE,
    faculty VARCHAR(20) NOT NULL,
    password_hash VARCHAR(60) NOT NULL,
    avatar VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS runs (
    run_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    player_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    day INT NOT NULL,
    warnings INT NOT NULL,
    score INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    defeat_cause VARCHAR(20),
    CONSTRAINT fk_runs_player FOREIGN KEY (player_id) REFERENCES players(player_id) ON DELETE CASCADE,
    INDEX ix_runs_score (status, score),
    CHECK (day >= 1 AND score >= 0 AND warnings BETWEEN 0 AND 3)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS run_events (
    event_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    run_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    event_type VARCHAR(24) NOT NULL,
    day INT NOT NULL,
    score INT NOT NULL,
    warnings INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    defeat_cause VARCHAR(20),
    sequence_no BIGINT NOT NULL,
    CONSTRAINT fk_events_run FOREIGN KEY (run_id) REFERENCES runs(run_id) ON DELETE CASCADE,
    CONSTRAINT uq_run_event_sequence UNIQUE (run_id, sequence_no)
) ENGINE=InnoDB;
