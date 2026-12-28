# Identity service

This Spring Boot service owns OTP authentication, phone changes, sessions and the current user. It also serves liveness at `GET /api/v1/health`. See the [OpenAPI contract](openapi.yaml) and [authentication guide](../../docs/authentication.md).

## Local build and run

Use the pinned Java 27 runtime and Docker from the [development guide](../../docs/development.md). From the repository root run

```sh
python3 scripts/prepare-postgres.py
./services/identity-service/mvnw --batch-mode verify
java -jar services/identity-service/target/identity-service-0.1.0-SNAPSHOT.jar
```

The default address is `127.0.0.1:8080`. Vite forwards `/api` to this address. OTP delivery defaults to disabled. Follow the authentication guide for the loopback-only fixture profile.

## Data ownership

This service replaces the former backend process and retains its V1–V3 Flyway history. Reuse the existing local database and configured authentication secret to preserve sessions. Stop the previous process before starting this one. Use service-specific runtime and migration credentials outside local development.

Keep identity tables, cleanup, request handling and transactional audit writes within this boundary. Future business modules must use an agreed identity contract instead of accessing session tables directly. The service does not issue business or property permissions.
