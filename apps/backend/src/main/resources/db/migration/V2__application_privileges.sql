-- The migration login owns these tables. The application login must never own them.
REVOKE ALL ON SCHEMA "${flyway:defaultSchema}" FROM PUBLIC;
GRANT USAGE ON SCHEMA "${flyway:defaultSchema}" TO "${appRole}";

REVOKE ALL ON audit_events, record_versions, archive_records, idempotency_records FROM PUBLIC;
REVOKE ALL ON audit_events, record_versions, archive_records, idempotency_records FROM "${appRole}";
GRANT SELECT, INSERT ON audit_events, record_versions, archive_records TO "${appRole}";
GRANT SELECT, INSERT, UPDATE, DELETE ON idempotency_records TO "${appRole}";
