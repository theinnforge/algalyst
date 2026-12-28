CREATE TABLE users (
    id uuid PRIMARY KEY,
    phone varchar(16) NOT NULL UNIQUE CHECK (phone ~ '^\+[1-9][0-9]{7,14}$'),
    status varchar(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    version bigint NOT NULL DEFAULT 0 CHECK (version >= 0),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE sessions (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users(id),
    token_hash char(64) NOT NULL UNIQUE,
    access_expires_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,
    created_at timestamptz NOT NULL,
    last_used_at timestamptz NOT NULL,
    version bigint NOT NULL DEFAULT 0 CHECK (version >= 0)
);
CREATE INDEX sessions_user_active ON sessions(user_id, created_at DESC) WHERE revoked_at IS NULL;
CREATE INDEX sessions_cleanup ON sessions(expires_at, revoked_at);

CREATE TABLE session_refresh_tokens (
    token_hash char(64) PRIMARY KEY,
    session_id uuid NOT NULL REFERENCES sessions(id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL,
    used_at timestamptz
);
CREATE INDEX session_refresh_tokens_session ON session_refresh_tokens(session_id);

CREATE TABLE otp_challenges (
    id uuid PRIMARY KEY,
    phone varchar(16) NOT NULL CHECK (phone ~ '^\+[1-9][0-9]{7,14}$'),
    purpose varchar(16) NOT NULL CHECK (purpose IN ('LOGIN', 'PHONE_CHANGE')),
    requester_user_id uuid REFERENCES users(id),
    requester_session_id uuid REFERENCES sessions(id) ON DELETE CASCADE,
    code_hash char(64) NOT NULL,
    attempts integer NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 5),
    delivery_state varchar(16) NOT NULL CHECK (delivery_state IN ('SENT', 'FAILED')),
    channel varchar(16) NOT NULL CHECK (channel IN ('SMS', 'WHATSAPP')),
    created_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL,
    consumed_at timestamptz,
    CHECK ((purpose = 'LOGIN' AND requester_user_id IS NULL AND requester_session_id IS NULL)
        OR (purpose = 'PHONE_CHANGE' AND requester_user_id IS NOT NULL AND requester_session_id IS NOT NULL))
);
CREATE INDEX otp_challenges_phone ON otp_challenges(phone, created_at DESC);
CREATE INDEX otp_challenges_cleanup ON otp_challenges(expires_at);

CREATE TABLE auth_rate_limits (
    key_hash char(64) PRIMARY KEY,
    requests integer NOT NULL CHECK (requests > 0),
    expires_at timestamptz NOT NULL
);
CREATE INDEX auth_rate_limits_cleanup ON auth_rate_limits(expires_at);

REVOKE ALL ON users, sessions, session_refresh_tokens, otp_challenges, auth_rate_limits FROM PUBLIC;
REVOKE ALL ON users, sessions, session_refresh_tokens, otp_challenges, auth_rate_limits FROM "${appRole}";
GRANT SELECT, INSERT ON users TO "${appRole}";
GRANT UPDATE (phone, status, version, updated_at) ON users TO "${appRole}";
GRANT SELECT, INSERT, UPDATE, DELETE ON sessions, session_refresh_tokens, otp_challenges,
    auth_rate_limits TO "${appRole}";
