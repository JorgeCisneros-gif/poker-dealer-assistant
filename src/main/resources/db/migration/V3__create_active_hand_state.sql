CREATE TABLE active_hand_state (
    game_id UUID PRIMARY KEY,
    session_id UUID NOT NULL,
    hand_number BIGINT NOT NULL,
    stage VARCHAR(20) NOT NULL,
    schema_version INTEGER NOT NULL DEFAULT 1,
    state_json JSONB NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_active_hand_state_session FOREIGN KEY (session_id)
        REFERENCES game_session(id) ON DELETE CASCADE,
    CONSTRAINT uk_active_hand_state_session UNIQUE (session_id),
    CONSTRAINT chk_active_hand_state_hand_number CHECK (hand_number > 0),
    CONSTRAINT chk_active_hand_state_schema_version CHECK (schema_version > 0),
    CONSTRAINT chk_active_hand_state_stage CHECK
        (stage IN ('PRE_FLOP', 'FLOP', 'TURN', 'RIVER', 'SHOWDOWN', 'COMPLETED'))
);
CREATE INDEX idx_active_hand_state_session ON active_hand_state(session_id);
CREATE INDEX idx_active_hand_state_updated_at ON active_hand_state(updated_at);
