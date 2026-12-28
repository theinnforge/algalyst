CREATE TABLE businesses (
    id uuid PRIMARY KEY,
    name varchar(120) NOT NULL CHECK (btrim(name) <> ''),
    created_by uuid NOT NULL,
    onboarding_key uuid NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    archived_at timestamptz,
    UNIQUE (created_by, onboarding_key)
);

CREATE TABLE properties (
    id uuid PRIMARY KEY,
    business_id uuid NOT NULL REFERENCES businesses(id),
    name varchar(120) NOT NULL CHECK (btrim(name) <> ''),
    registration_slug varchar(64) NOT NULL UNIQUE,
    time_zone varchar(64) NOT NULL,
    enrolled_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version bigint NOT NULL DEFAULT 0,
    archived_at timestamptz,
    UNIQUE (business_id, id)
);

CREATE TABLE business_memberships (
    id uuid PRIMARY KEY,
    business_id uuid NOT NULL REFERENCES businesses(id),
    user_id uuid NOT NULL,
    role varchar(20) NOT NULL CHECK (role IN ('OWNER', 'CO_ADMIN')),
    version bigint NOT NULL DEFAULT 0,
    archived_at timestamptz,
    UNIQUE (business_id, user_id, role),
    UNIQUE (business_id, id)
);

CREATE TABLE onboarding_events (
    id uuid PRIMARY KEY,
    business_id uuid NOT NULL UNIQUE REFERENCES businesses(id),
    property_id uuid NOT NULL,
    membership_id uuid NOT NULL,
    actor_id uuid NOT NULL,
    request_id varchar(64) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (business_id, property_id) REFERENCES properties(business_id, id),
    FOREIGN KEY (business_id, membership_id) REFERENCES business_memberships(business_id, id)
);

GRANT SELECT, INSERT ON businesses, properties, business_memberships, onboarding_events TO "${appRole}";
