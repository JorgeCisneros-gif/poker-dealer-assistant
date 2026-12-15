CREATE TABLE game_session (
    id UUID PRIMARY KEY,
    table_id UUID NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    table_capacity INTEGER NOT NULL,
    dealer_button_seat_number INTEGER,
    current_hand_number BIGINT NOT NULL DEFAULT 0,
    current_hand_id UUID,
    small_blind BIGINT NOT NULL,
    big_blind BIGINT NOT NULL,
    ante BIGINT NOT NULL DEFAULT 0,
    betting_structure VARCHAR(20) NOT NULL,
    minimum_bet BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_game_session_status
        CHECK (status IN ('ACTIVE', 'COMPLETED')),
    CONSTRAINT chk_game_session_capacity
        CHECK (table_capacity >= 2),
    CONSTRAINT chk_game_session_hand_number
        CHECK (current_hand_number >= 0),
    CONSTRAINT chk_game_session_blinds
        CHECK (small_blind > 0 AND big_blind >= small_blind AND ante >= 0),
    CONSTRAINT chk_game_session_minimum_bet
        CHECK (minimum_bet > 0),
    CONSTRAINT chk_game_session_dealer_seat
        CHECK (dealer_button_seat_number IS NULL OR
               (dealer_button_seat_number > 0 AND dealer_button_seat_number <= table_capacity))
);

CREATE INDEX idx_game_session_status ON game_session(status);

CREATE TABLE game_session_player (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL,
    player_id UUID NOT NULL,
    player_name VARCHAR(120) NOT NULL,
    seat_number INTEGER NOT NULL,
    stack BIGINT NOT NULL,

    CONSTRAINT fk_game_session_player_session
        FOREIGN KEY (session_id) REFERENCES game_session(id) ON DELETE CASCADE,
    CONSTRAINT uk_game_session_player_seat
        UNIQUE (session_id, seat_number),
    CONSTRAINT uk_game_session_player_identity
        UNIQUE (session_id, player_id),
    CONSTRAINT chk_game_session_player_seat
        CHECK (seat_number > 0),
    CONSTRAINT chk_game_session_player_stack
        CHECK (stack >= 0)
);

CREATE INDEX idx_game_session_player_session
    ON game_session_player(session_id);
