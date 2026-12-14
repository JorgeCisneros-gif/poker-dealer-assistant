CREATE TABLE hand_history (
                              id UUID PRIMARY KEY,
                              game_id UUID NOT NULL,
                              hand_number BIGINT NOT NULL,
                              created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                              CONSTRAINT uk_hand_history_game_hand
                                  UNIQUE (game_id, hand_number),

                              CONSTRAINT chk_hand_history_number
                                  CHECK (hand_number > 0)
);

CREATE INDEX idx_hand_history_game_id
    ON hand_history (game_id);


CREATE TABLE hand_event (
                            event_id UUID PRIMARY KEY,
                            history_id UUID NOT NULL,
                            sequence BIGINT NOT NULL,
                            occurred_at TIMESTAMPTZ NOT NULL,
                            type VARCHAR(50) NOT NULL,
                            stage VARCHAR(30) NOT NULL,
                            seat_number INTEGER,
                            action VARCHAR(50),
                            amount BIGINT NOT NULL DEFAULT 0,
                            cards JSONB NOT NULL DEFAULT '[]'::JSONB,
                            details JSONB NOT NULL DEFAULT '{}'::JSONB,

                            CONSTRAINT fk_hand_event_history
                                FOREIGN KEY (history_id)
                                    REFERENCES hand_history (id)
                                    ON DELETE CASCADE,

                            CONSTRAINT uk_hand_event_sequence
                                UNIQUE (history_id, sequence),

                            CONSTRAINT chk_hand_event_sequence
                                CHECK (sequence > 0),

                            CONSTRAINT chk_hand_event_amount
                                CHECK (amount >= 0),

                            CONSTRAINT chk_hand_event_seat
                                CHECK (seat_number IS NULL OR seat_number > 0)
);

CREATE INDEX idx_hand_event_history_sequence
    ON hand_event (history_id, sequence);