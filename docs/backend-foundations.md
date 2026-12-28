# Backend foundation contracts

[Development setup](development.md) · [P03 completion](implementation/reports/P03.md)

P03 introduces PostgreSQL persistence, HTTP conventions, transactional retry support and history. It exposes no business mutation or history-browsing endpoints. Identity/session behavior starts in P04; membership authorization starts in P06; content journals/outbox/MongoDB projections start in P10.

## Run and verify

From the repository root with the pinned Java/Node toolchains and Docker Desktop running:

```powershell
py -3 scripts/prepare-postgres.py
.\services\identity-service\mvnw.cmd --batch-mode spotless:apply
.\services\identity-service\mvnw.cmd --batch-mode verify
node scripts/verify-gates.mjs --backend
npm.cmd run check
```

On Linux/macOS use `python3`, `./services/identity-service/mvnw`, and `npm`. Formatting is an explicit working-tree operation; `verify` and CI check formatting without rewriting it. Bootstrap handles both existing P01/P02 volumes and fresh containers; it never deletes volumes. All fixture credentials in that script are synthetic and restricted to localhost development/CI. It must not target a deployed database.

The PostgreSQL tests are mandatory in Maven's normal test phase. They create unique `p03_test_*` schemas, migrate them as `algalyst_migrator`, execute business transactions as `algalyst_app`, then drop only their own schemas. No H2 replacement, database-unavailable skip, production fixture or permanent test business table exists. `P03_TEST_DATABASE_URL` may select a separate synthetic database using those same local fixture roles; omit `currentSchema` from that URL. A missing database fails the suite.

## Database and transaction boundaries

Flyway owns versioned schema changes. V1 installs `audit_events`, `record_versions`, `archive_records` and `idempotency_records`; V2 grants append/read privileges on history and bounded maintenance privileges on technical replay records. The application cannot create tables or update/delete/truncate history. Migration and application credentials are separate; ordinary application credentials must never own tables or inherit the migration role. Business tables and their scoped foreign keys arrive with their feature phases.

Application settings use `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`; migration settings independently use `MIGRATION_DATABASE_URL`, `MIGRATION_DATABASE_USER`, `MIGRATION_DATABASE_PASSWORD`. `DATABASE_SCHEMA` defaults to `algalyst`; the application URL must set its `currentSchema` to the same schema. Configured role/schema identifiers are trusted deployment configuration. Production must supply its own credentials and TLS connection settings; do not deploy the synthetic defaults. Migration startup is fail-fast; once started, `/api/v1/health` remains a dependency-free liveness response.

Spring JDBC keeps SQL and transaction boundaries explicit. Add repositories within their business modules rather than a global entity repository. `Scope` and `ActorContext` are internal values supplied after authorization; accepting ownership headers or client actor IDs does not authorize a request. Every feature repository must constrain reads and writes by business/property, and reject mismatches without revealing foreign records. P03's test-only aggregate demonstrates these predicates.

Scopes explicitly distinguish global identity (`Scope.global()`), business ownership (`Scope.business(id)`) and property ownership (`new Scope(businessId, propertyId)`). A property cannot exist in a context without its business. Missing or invalid client context must never become a global-access fallback. PostgreSQL `NULLS NOT DISTINCT` uniqueness protects global/business retry keys too; derived scope keys make history foreign keys enforce ownership even when a scope has no property or business.

UUIDs identify records. PostgreSQL `timestamptz` stores instants, JDBC sessions use UTC, and APIs expose timestamps as epoch-millisecond integers. Use the injected UTC `Clock`; derive business dates/schedules with `FoundationConfiguration.BUSINESS_ZONE` (`Asia/Kolkata`). Money uses signed `bigint` paise / `Money`, with exact overflow-checked arithmetic; each business operation enforces its amount rules. Billing months remain explicit when introduced. Versioned writes match ownership, entity ID, current version and archive state; `VersionedWrites.requireOne` turns failed optimistic writes into a safe conflict.

## HTTP contracts and retries

OpenAPI components and shared TypeScript types define `ApiError` and `PageResult`. Errors contain `code`, a safe `message`, `requestId`, and numeric `timestamp`. `X-Request-ID` accepts 1–64 ASCII letters/digits/periods/underscores/hyphens; invalid values are replaced with a UUID. The ID is returned on success and failure and bound to the logging context only for that request. Validation, unreadable JSON and unexpected failures never return rejected values, exception text, stack traces or SQL. Stale writes, incompatible state and payload mismatch return 409. Unauthorized scoped resources will use the same unavailable-resource response as nonexistent resources.

Pages are zero-based, default size 20, maximum size 100, with `items`, `page`, `size` and `total`. Each feature must allowlist filters/sort fields and specify deterministic ordering; no public list operation is introduced here.

Protected operations explicitly require `Idempotency-Key`. `Idempotency.execute` scopes each key by actor/business/property and a stable operation identifier including HTTP method/route. Pass the exact validated request bytes (include relevant query/path inputs in the fingerprint bytes). Always authorize and validate request input in `authorizeAndValidate`, including on replay; validate current business state inside the mutation callback. The SQL upsert locks concurrent duplicates; successful result storage, business mutations and audit inserts share one transaction. Same key and bytes replay the original successful status/body; changed bytes conflict; failed operations roll back their claim and can retry. No independent SQL/MongoDB writes occur.

Only small, non-sensitive business responses belong in replay storage; use opaque result IDs, not documents, OTPs, tokens or credential values. Response headers are not stored. Feature controllers must reconstruct any safe headers deterministically. Stored successful status is 200–299 and body is bounded to 65,536 characters. Callers must not swallow a failed transactional operation and commit surrounding partial work.

## History and retention

Call `History.append` within the same writable transaction as the scoped business change. It records actor, ownership, action, entity, request ID, UTC time, and version. Archive/restore operations append permanent archive events; future feature repositories perform logical archival and enforce version/state predicates, rather than deleting records. Duplicate entity versions are rejected. No public purge API exists.

P03's `SafeSnapshot` permits only redacted or lifecycle/version metadata. It cannot accept arbitrary personal payloads. Feature phases must explicitly add safe projections or authenticated encryption/key handling before retaining sensitive prior business content; never serialize entire entities into history. Redaction is intentional and cannot reconstruct secret values.

Technical retention is separate from permanent business history:

| Record class | Bounded policy | Owner |
| --- | --- | --- |
| Successful idempotency replay | Retain at least 24 hours; one batch of at most 500 expired records every 15 minutes | P03 |
| OTP challenges | Five-minute validity from the product spec; remove expired/consumed challenges after 24 hours, at most 500 rows per 15-minute pass; never copy OTP material into business history | P04 implements the policy with its tables |
| Sessions | Remove expired/revoked sessions after 24 hours, at most 500 rows per 15-minute pass; active-session expiry/refresh semantics belong to P04 | P04 implements the policy with its tables |
| Infrastructure logs | Initial maximum age 30 days with rotation; no auth secrets or personal payloads | P11 configures storage and rotation |
| Audit/version/archive history | No automatic deletion by the application role | P03 and feature owners |

Replay retention uses ISO-8601 duration property `algalyst.idempotency.retention` (default `PT24H`); batch size is 1–1000 (default 500), delay defaults to `PT15M`. Cleanup uses `FOR UPDATE SKIP LOCKED`, never touches history, and can safely run in additional instances. A key can execute again after its record is removed; durable business uniqueness constraints remain required. OTP/session/log tables are not created merely to demonstrate a cleanup task. Their owners must implement concrete retention when those records appear. Backup retention and the pre-release identity-document privacy review remain separately governed by the product specification.

## Dependency baseline

New starters and PostgreSQL/Flyway modules inherit the existing pinned Spring Boot 4.2.0 BOM: Flyway 12.11.0, PostgreSQL JDBC 42.7.14 and Spring Framework 7.1.0. This keeps managed dependencies aligned rather than overriding individual versions. The official [Spring Boot initialization guide](https://docs.spring.io/spring-boot/how-to/data-initialization.html) specifies the Flyway starter plus PostgreSQL-specific module. [Flyway's PostgreSQL page](https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database) currently lists PostgreSQL 18 as verified; compatibility with the repository's PostgreSQL 19.0 image must be established by the real migration suite. No downgrade, warning suppression or unverified framework upgrade is included.
