-- Local and CI only. Run through psql as the bootstrap administrator.
SELECT 'CREATE DATABASE algalyst_business'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'algalyst_business') \gexec
\connect algalyst_business
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'business_migrator') THEN
        CREATE ROLE business_migrator LOGIN PASSWORD 'synthetic-local-business-migration' NOINHERIT;
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'business_app') THEN
        CREATE ROLE business_app LOGIN PASSWORD 'synthetic-local-business' NOINHERIT;
    END IF;
END
$$;
REVOKE ALL ON DATABASE algalyst_business FROM PUBLIC;
GRANT CONNECT ON DATABASE algalyst_business TO business_migrator, business_app;
CREATE SCHEMA IF NOT EXISTS business AUTHORIZATION business_migrator;
GRANT USAGE ON SCHEMA business TO business_app;
