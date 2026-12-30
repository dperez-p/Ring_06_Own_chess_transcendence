-- V2: games and their moves.

CREATE TABLE games (
    id         BIGSERIAL PRIMARY KEY,
    white_id   BIGINT       NOT NULL REFERENCES users(id),
    black_id   BIGINT       REFERENCES users(id),      -- NULL until an opponent joins
    status     VARCHAR(20)  NOT NULL,
    fen        VARCHAR(100) NOT NULL,                   -- current position
    winner_id  BIGINT       REFERENCES users(id),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ended_at   TIMESTAMPTZ,
    version    BIGINT       NOT NULL DEFAULT 0,         -- optimistic locking
    CONSTRAINT different_players CHECK (black_id IS NULL OR black_id <> white_id)
);

CREATE TABLE moves (
    id          BIGSERIAL PRIMARY KEY,
    game_id     BIGINT       NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    move_number INT          NOT NULL,
    from_square VARCHAR(2)   NOT NULL,
    to_square   VARCHAR(2)   NOT NULL,
    promotion   VARCHAR(1),
    fen_after   VARCHAR(100) NOT NULL,
    played_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Two moves can never have the same number in the same game.
    CONSTRAINT unique_move_per_game UNIQUE (game_id, move_number)
);

CREATE INDEX idx_games_white ON games(white_id);
CREATE INDEX idx_games_black ON games(black_id);
