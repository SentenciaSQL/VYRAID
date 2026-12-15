CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(320) NOT NULL UNIQUE,
    display_name VARCHAR(80) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    avatar_url VARCHAR(1024),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE user_preferences (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    locale VARCHAR(16) NOT NULL DEFAULT 'es-ES',
    theme VARCHAR(16) NOT NULL DEFAULT 'dark',
    default_game_id VARCHAR(64),
    profile_visibility VARCHAR(24) NOT NULL DEFAULT 'PRIVATE',
    notify_sync BOOLEAN NOT NULL DEFAULT TRUE,
    extras JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE oauth_states (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider VARCHAR(64) NOT NULL,
    state VARCHAR(128) NOT NULL UNIQUE,
    redirect_after VARCHAR(512),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE games (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(120) NOT NULL UNIQUE,
    publisher VARCHAR(120),
    provider VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    status_reason TEXT,
    documentation_url VARCHAR(512),
    capabilities JSONB NOT NULL DEFAULT '[]'::jsonb,
    platforms JSONB NOT NULL DEFAULT '[]'::jsonb,
    icon_key VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE connected_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    provider VARCHAR(64) NOT NULL,
    platform VARCHAR(64),
    external_id VARCHAR(191) NOT NULL,
    display_name VARCHAR(191),
    access_token_encrypted TEXT,
    refresh_token_encrypted TEXT,
    token_expires_at TIMESTAMPTZ,
    scopes VARCHAR(512),
    status VARCHAR(32) NOT NULL DEFAULT 'LINKED',
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    last_synced_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, game_id, external_id)
);

CREATE INDEX idx_connected_accounts_user ON connected_accounts (user_id);

CREATE TABLE player_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connected_account_id UUID NOT NULL UNIQUE REFERENCES connected_accounts (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    external_id VARCHAR(191) NOT NULL,
    display_name VARCHAR(191),
    platform VARCHAR(64),
    avatar_url VARCHAR(1024),
    normalized_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    synced_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE player_statistics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connected_account_id UUID NOT NULL REFERENCES connected_accounts (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    mode VARCHAR(64) NOT NULL DEFAULT 'overall',
    snapshot_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    metrics JSONB NOT NULL DEFAULT '[]'::jsonb,
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE INDEX idx_player_statistics_account_mode ON player_statistics (connected_account_id, mode, snapshot_at DESC);

CREATE TABLE matches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connected_account_id UUID NOT NULL REFERENCES connected_accounts (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    external_match_id VARCHAR(191) NOT NULL,
    mode VARCHAR(80),
    started_at TIMESTAMPTZ,
    duration_seconds INTEGER,
    result VARCHAR(24),
    metrics JSONB NOT NULL DEFAULT '[]'::jsonb,
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    UNIQUE (connected_account_id, external_match_id)
);

CREATE INDEX idx_matches_account_started ON matches (connected_account_id, started_at DESC);

CREATE TABLE game_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connected_account_id UUID NOT NULL REFERENCES connected_accounts (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    external_item_id VARCHAR(191) NOT NULL,
    instance_id VARCHAR(191),
    character_id VARCHAR(191),
    name VARCHAR(255),
    category VARCHAR(80),
    rarity VARCHAR(64),
    icon_url VARCHAR(1024),
    quantity INTEGER NOT NULL DEFAULT 1,
    location VARCHAR(64),
    equipped BOOLEAN NOT NULL DEFAULT FALSE,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE INDEX idx_game_items_account ON game_items (connected_account_id);

CREATE TABLE equipment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connected_account_id UUID NOT NULL REFERENCES connected_accounts (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    character_id VARCHAR(191),
    slot VARCHAR(80) NOT NULL,
    game_item_id UUID REFERENCES game_items (id) ON DELETE SET NULL,
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE INDEX idx_equipment_account ON equipment (connected_account_id, character_id);

CREATE TABLE challenges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connected_account_id UUID NOT NULL REFERENCES connected_accounts (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    external_id VARCHAR(191) NOT NULL,
    name VARCHAR(255),
    description TEXT,
    progress NUMERIC(12, 4),
    objective NUMERIC(12, 4),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    rewards JSONB NOT NULL DEFAULT '[]'::jsonb,
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    UNIQUE (connected_account_id, external_id)
);

CREATE TABLE player_comparisons (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    requester_user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    game_id VARCHAR(64) NOT NULL REFERENCES games (id),
    mode VARCHAR(64) NOT NULL DEFAULT 'overall',
    left_account_id UUID NOT NULL REFERENCES connected_accounts (id) ON DELETE CASCADE,
    right_identifier VARCHAR(255) NOT NULL,
    right_account_id UUID REFERENCES connected_accounts (id) ON DELETE SET NULL,
    result JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE sync_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connected_account_id UUID NOT NULL REFERENCES connected_accounts (id) ON DELETE CASCADE,
    trigger VARCHAR(24) NOT NULL,
    status VARCHAR(24) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    finished_at TIMESTAMPTZ,
    scopes JSONB NOT NULL DEFAULT '[]'::jsonb,
    error_message TEXT,
    details JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE INDEX idx_sync_history_account ON sync_history (connected_account_id, started_at DESC);

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT,
    read BOOLEAN NOT NULL DEFAULT FALSE,
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user ON notifications (user_id, created_at DESC);
