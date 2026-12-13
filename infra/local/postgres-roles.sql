-- Synthetic local/CI credentials only. Never apply this file to a deployed environment.
-- Works on existing volumes too; invoke with the existing local bootstrap administrator.
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'algalyst_migrator') THEN
        CREATE ROLE algalyst_migrator LOGIN PASSWORD 'synthetic-local-migrator'
            NOSUPERUSER NOCREATEDB NOCREATEROLE NOINHERIT;
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'algalyst_app') THEN
        CREATE ROLE algalyst_app LOGIN PASSWORD 'synthetic-local-app'
            NOSUPERUSER NOCREATEDB NOCREATEROLE NOINHERIT;
    END IF;
END
$$;

REVOKE CREATE ON SCHEMA public FROM PUBLIC;
DO $$
BEGIN
    EXECUTE format('GRANT CONNECT, CREATE ON DATABASE %I TO algalyst_migrator', current_database());
    EXECUTE format('GRANT CONNECT ON DATABASE %I TO algalyst_app', current_database());
END
$$;
CREATE SCHEMA IF NOT EXISTS algalyst AUTHORIZATION algalyst_migrator;
