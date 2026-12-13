CREATE TABLE audit_events (
    id uuid PRIMARY KEY,
    business_id uuid,
    property_id uuid,
    actor_id uuid NOT NULL,
    action varchar(16) NOT NULL CHECK (action IN ('CREATE', 'UPDATE', 'ARCHIVE', 'RESTORE')),
    entity_type varchar(64) NOT NULL,
    entity_id uuid NOT NULL,
    request_id varchar(64) NOT NULL,
    created_at timestamptz NOT NULL,
    scope_key text GENERATED ALWAYS AS
        (coalesce(business_id::text, 'global') || '/' || coalesce(property_id::text, 'business')) STORED,
    CHECK (property_id IS NULL OR business_id IS NOT NULL),
    UNIQUE (id, scope_key, entity_type, entity_id)
);

CREATE INDEX audit_events_scope_entity ON audit_events
    (business_id, property_id, entity_type, entity_id, created_at);

CREATE TABLE record_versions (
    id uuid PRIMARY KEY,
    audit_event_id uuid NOT NULL UNIQUE,
    business_id uuid,
    property_id uuid,
    entity_type varchar(64) NOT NULL,
    entity_id uuid NOT NULL,
    version bigint NOT NULL CHECK (version >= 0),
    before_snapshot jsonb NOT NULL CHECK (jsonb_typeof(before_snapshot) = 'object'),
    after_snapshot jsonb NOT NULL CHECK (jsonb_typeof(after_snapshot) = 'object'),
    created_at timestamptz NOT NULL,
    scope_key text GENERATED ALWAYS AS
        (coalesce(business_id::text, 'global') || '/' || coalesce(property_id::text, 'business')) STORED,
    CHECK (property_id IS NULL OR business_id IS NOT NULL),
    UNIQUE NULLS NOT DISTINCT (business_id, property_id, entity_type, entity_id, version),
    FOREIGN KEY (audit_event_id, scope_key, entity_type, entity_id)
        REFERENCES audit_events(id, scope_key, entity_type, entity_id)
);

CREATE TABLE archive_records (
    id uuid PRIMARY KEY,
    audit_event_id uuid NOT NULL UNIQUE,
    business_id uuid,
    property_id uuid,
    entity_type varchar(64) NOT NULL,
    entity_id uuid NOT NULL,
    version bigint NOT NULL CHECK (version >= 0),
    action varchar(16) NOT NULL CHECK (action IN ('ARCHIVE', 'RESTORE')),
    retained_snapshot jsonb NOT NULL CHECK (jsonb_typeof(retained_snapshot) = 'object'),
    created_at timestamptz NOT NULL,
    scope_key text GENERATED ALWAYS AS
        (coalesce(business_id::text, 'global') || '/' || coalesce(property_id::text, 'business')) STORED,
    CHECK (property_id IS NULL OR business_id IS NOT NULL),
    UNIQUE NULLS NOT DISTINCT (business_id, property_id, entity_type, entity_id, version),
    FOREIGN KEY (audit_event_id, scope_key, entity_type, entity_id)
        REFERENCES audit_events(id, scope_key, entity_type, entity_id)
);

CREATE TABLE idempotency_records (
    id uuid PRIMARY KEY,
    business_id uuid,
    property_id uuid,
    actor_id uuid NOT NULL,
    operation varchar(128) NOT NULL,
    idempotency_key varchar(128) NOT NULL,
    request_hash char(64) NOT NULL,
    response_status integer,
    response_body text CHECK (char_length(response_body) <= 65536),
    created_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL CHECK (expires_at > created_at),
    CHECK ((response_status IS NULL AND response_body IS NULL) OR
           (response_status IS NOT NULL AND response_status BETWEEN 200 AND 299
            AND response_body IS NOT NULL)),
    CHECK (property_id IS NULL OR business_id IS NOT NULL),
    UNIQUE NULLS NOT DISTINCT (business_id, property_id, actor_id, operation, idempotency_key)
);

CREATE INDEX idempotency_records_expiry ON idempotency_records(expires_at, id);
