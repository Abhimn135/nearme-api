CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(32)  NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS profiles (
    id           UUID PRIMARY KEY,
    user_id      UUID             NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    display_name VARCHAR(80)      NOT NULL,
    bio          VARCHAR(280)     NOT NULL DEFAULT '',
    avatar_url   VARCHAR(512),
    latitude     DOUBLE PRECISION,
    longitude    DOUBLE PRECISION,
    location     geography(Point, 4326),
    is_online    BOOLEAN          NOT NULL DEFAULT FALSE,
    last_seen_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_profiles_location_gist
    ON profiles USING GIST (location);

CREATE TABLE IF NOT EXISTS chat_messages (
    id                   UUID PRIMARY KEY,
    sender_profile_id    UUID         NOT NULL REFERENCES profiles (id) ON DELETE CASCADE,
    recipient_profile_id UUID         NOT NULL REFERENCES profiles (id) ON DELETE CASCADE,
    content              VARCHAR(2000) NOT NULL,
    sent_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_chat_messages_pair_sent
    ON chat_messages (sender_profile_id, recipient_profile_id, sent_at DESC);
