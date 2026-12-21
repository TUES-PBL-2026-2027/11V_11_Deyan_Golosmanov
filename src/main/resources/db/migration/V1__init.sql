-- SceneIt: initial database schema
-- Location in the repo: src/main/resources/db/migration/V1__init.sql (run by Flyway)

CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE media (
    id           BIGSERIAL    PRIMARY KEY,
    tmdb_id      INTEGER      NOT NULL,
    media_type   VARCHAR(5)   NOT NULL CHECK (media_type IN ('MOVIE', 'SHOW')),
    title        VARCHAR(255) NOT NULL,
    release_year SMALLINT     CHECK (release_year BETWEEN 1870 AND 2100),
    poster_path  VARCHAR(255),
    CONSTRAINT uq_media_tmdb UNIQUE (tmdb_id, media_type)
);

CREATE TABLE genres (
    id            SERIAL      PRIMARY KEY,
    tmdb_genre_id INTEGER     NOT NULL UNIQUE,
    name          VARCHAR(50) NOT NULL
);

CREATE TABLE media_genres (
    media_id BIGINT  NOT NULL REFERENCES media (id) ON DELETE CASCADE,
    genre_id INTEGER NOT NULL REFERENCES genres (id) ON DELETE CASCADE,
    PRIMARY KEY (media_id, genre_id)
);

CREATE TABLE watch_logs (
    id         BIGSERIAL     PRIMARY KEY,
    user_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    media_id   BIGINT        NOT NULL REFERENCES media (id),
    status     VARCHAR(10)   NOT NULL CHECK (status IN ('WATCHED', 'WATCHLIST')),
    rating     SMALLINT      CHECK (rating BETWEEN 1 AND 10),
    comment    VARCHAR(1000),
    watched_at DATE,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_watch_logs_user_media UNIQUE (user_id, media_id),
    -- a watchlist entry has not been watched yet, so it cannot have a rating or a date
    CONSTRAINT chk_watchlist_not_rated
        CHECK (status = 'WATCHED' OR (rating IS NULL AND watched_at IS NULL))
);

CREATE TABLE friendships (
    id           BIGSERIAL   PRIMARY KEY,
    requester_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    addressee_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status       VARCHAR(10) NOT NULL DEFAULT 'PENDING'
                 CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    responded_at TIMESTAMPTZ,
    CONSTRAINT chk_no_self_friendship CHECK (requester_id <> addressee_id),
    -- responded_at is set exactly when the request has been answered
    CONSTRAINT chk_responded_matches_status
        CHECK ((status = 'PENDING') = (responded_at IS NULL))
);

-- one friendship per pair of users, in either direction (A->B blocks B->A)
CREATE UNIQUE INDEX uq_friendships_pair
    ON friendships (LEAST(requester_id, addressee_id), GREATEST(requester_id, addressee_id));

CREATE TABLE comments (
    id           BIGSERIAL     PRIMARY KEY,
    watch_log_id BIGINT        NOT NULL REFERENCES watch_logs (id) ON DELETE CASCADE,
    author_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    text         VARCHAR(1000) NOT NULL CHECK (length(trim(text)) > 0),
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- the activity feed reads a user's newest logs first
CREATE INDEX idx_watch_logs_user_updated ON watch_logs (user_id, updated_at DESC);
-- recommendations look up who logged a given title
CREATE INDEX idx_watch_logs_media ON watch_logs (media_id);
-- the comments under one log, in order
CREATE INDEX idx_comments_watch_log ON comments (watch_log_id, created_at);
-- finding a user's friends from the addressee side (the pair index covers the rest)
CREATE INDEX idx_friendships_addressee ON friendships (addressee_id);
