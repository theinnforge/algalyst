# Business service

The service runs independently on loopback port 8081. [OpenAPI](openapi.yaml) describes the health check and two onboarding endpoints tracked in [the API tracker](../../docs/implementation/api-plan.csv).

## Run locally

Use the [pinned Java and Docker toolchain](../../docs/development.md). From the repository root run

```sh
python3 scripts/prepare-postgres.py
./services/business-service/mvnw --batch-mode verify
java -jar services/business-service/target/business-service-0.1.0-SNAPSHOT.jar
```

Check `GET http://127.0.0.1:8081/api/v1/health`. This endpoint reports process liveness independently of identity.

## Boundaries

- The business database is `algalyst_business` on the same local PostgreSQL server as identity. Only the migration role owns the business schema. Use separate database URLs and credentials from [application.properties](src/main/resources/application.properties) outside local development.
- Spring RestClient calls identity's GET and POST `/api/v1/me/platform-access` at `IDENTITY_URL` (default `http://127.0.0.1:8080`). GET checks the platform actor. POST also validates the active owner and CSRF proof. Remote identity requires HTTPS.
- Configure `PLATFORM_ADMIN_IDS` on **identity-service** with comma-separated, trusted user UUIDs from your administrative provisioning process. The default grants nobody access. Restart identity to apply changes. The initial business owner receives no platform privileges.

## Try onboarding locally

Use the [local fixture profile](../../docs/authentication.md) to sign in two synthetic users. Obtain each stable ID from its own GET `/api/v1/me`. Restart identity with only the intended platform user's ID in `PLATFORM_ADMIN_IDS`. Set `AUTH_COOKIE_SECURE=false` for business only when matching the loopback identity fixture profile. Restart Vite to load its business route (override with `BUSINESS_URL`).

With the administrator's cookies, fetch a fresh token from GET `/api/v1/auth/csrf` after login. Send POST `/api/v1/platform/businesses` with JSON, `X-CSRF-TOKEN`, and a new UUID in `Idempotency-Key`. Replace the example owner ID with the second user's UUID.

```json
{
  "businessName": "Example Homes",
  "propertyName": "First House",
  "registrationSlug": "example-first-house",
  "timeZone": "Asia/Kolkata",
  "ownerId": "00000000-0000-4000-8000-000000000001"
}
```

An identical retry with the same actor and key returns the same 201 summary. Changed input or a taken slug returns 409. Read the summary with GET `/api/v1/platform/businesses/{id}`. Both routes are platform-only. The actor check happens before the business transaction. Identity and business do not share a transaction.
