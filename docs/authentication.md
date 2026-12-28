# Authentication and account security

[Development setup](development.md) · [P04 brief](implementation/phases/P04.md) · [OpenAPI](../services/identity-service/openapi.yaml)

P04 adds phone OTP login, current-user profile, session renewal/logout, session listing/revocation and verified phone changes on web. Memberships, property selection and business permissions remain P06; Android authentication remains deferred with P05. The user chose deterministic local delivery for this phase. No real messages are sent; provider configuration and real delivery verification remain release requirements.

## Verify the implementation

From the repository root in Windows PowerShell, using the pinned Java/Node versions and Docker Desktop:

```powershell
py -3 scripts/prepare-postgres.py
.\services\identity-service\mvnw.cmd --batch-mode spotless:apply verify
node scripts/verify-gates.mjs --backend
npm.cmd run check
```

On Linux/macOS use `python3`, `./services/identity-service/mvnw` and `npm`. The Java tests require real PostgreSQL, create unique synthetic schemas and remove only their own schemas. P03's foundational fixture explicitly stays on V2; P04's suite tests both clean V3 installation and V2→V3 upgrade. Actual-application tests migrate the full current schema. No database check is skipped in favor of an in-memory substitute.

## Preview the web login locally

Stop any previous backend process, then use a dedicated backend terminal with loopback binding. If a previous Expo Go session set `SERVER_ADDRESS=0.0.0.0`, override it for this preview:

```powershell
$env:SERVER_ADDRESS = "127.0.0.1"
.\services\identity-service\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

In a second terminal:

```powershell
npm.cmd run dev
```

Open `http://127.0.0.1:5173`. Local fixture numbers are `+12025550123`, `+12025550124`, and `+12025550125`; the deterministic fixture code is `123456`. These are documented synthetic inputs, not real delivery or user credentials. No code is returned by an API endpoint or printed to application logs. The local adapter rejects every other phone. SMS is the default; WhatsApp requires its own explicit button. Resending waits 60 seconds across both channels.

The `local` profile enables this adapter and non-Secure localhost cookies only when the backend is bound to `127.0.0.1`. Startup rejects local authentication on a public/LAN listener or without the explicit local profile. Default configuration uses Secure `__Host-` cookies and a disabled delivery adapter, so login fails closed until an actual provider implementation is configured. Do not deploy the local profile.

## Browser acceptance journey

1. Sign in with one fixture phone. Confirm loading, invalid-code feedback, resend countdown and explicit WhatsApp choice; a successful code opens account security.
2. Refresh the page and confirm the same account is restored. Browser credentials must be HttpOnly cookies, never local/session storage or JSON authentication tokens.
3. Sign in to the same fixture account in a second browser/private session after the cooldown. List both sessions and revoke the other one. Its next protected operation must require login.
4. Change to another fixture phone using its new-number code. Confirm the same user ID in `/api/v1/me`, updated phone and revocation of old sessions. Changing to a phone already owned by a different user must fail without merging users.
5. Sign out and confirm account/security pages require login. Inspect cookies/requests for SameSite=Strict, Path=/, CSRF headers and no credential values in JSON/errors. Only the explicit local profile permits non-Secure cookies; production-shaped cookie tests require Secure/HttpOnly and no Domain.
6. Stop the backend, retry, and restart it. Connection and authentication errors must be recoverable and must not expose server exceptions or submitted values.

These manual/browser checks must be recorded as actual observations before claiming them passed. Unit tests do not establish real browser cookie enforcement or real SMS delivery.

## Public contracts and storage

Public endpoints are `GET /api/v1/auth/csrf` and `POST /api/v1/auth/request`, `/auth/verify`, `/auth/refresh`. Authenticated endpoints are `/auth/logout`, `GET /me`, `GET /me/sessions`, `DELETE /me/sessions/{id}`, and `/me/phone/request` plus `/me/phone/verify`. All paths use `/api/v1`; all unsafe methods, including login and refresh, require the CSRF header. All protected operations derive identity from the server-validated cookie, never a client user/business/property ID.

V3 creates stable UUID users with normalized unique E.164 phones, hashed session/refresh credentials, challenge HMACs and hashed rate-limit buckets. Formatting spaces, parentheses, dots and hyphens are normalized; `00` becomes `+`; unprefixed ten-digit Indian mobile numbers use `+91`. Other international numbers require a country prefix. No phone number is a primary key.

OTPs have six ASCII digits, five-minute expiry, a 60-second resend cooldown and five valid-format verification attempts. A resend invalidates earlier challenges for that phone. Failed attempts and delivery failures commit their technical state; only successfully delivered, unconsumed, unexpired challenges can authenticate. Phone and challenge row locks serialize concurrent consumption. Provider failure never causes automatic WhatsApp delivery.

Hourly request limits are 5 per phone, 20 per IP and 10 per device; verification limits are 30/100/50 respectively. Refresh is also IP/device bounded. IP comes from the actual servlet connection; forwarded headers are not trusted by this code. P11 must configure trusted ingress handling deliberately before deployment. Device cookies are supplementary rate context, not proof of identity. Limit keys are HMACs, not raw phones/IPs/device values.

Access credentials expire after 15 minutes. Refresh credentials rotate once per successful renewal, with a fixed 30-day absolute session expiry. Reusing a retained used refresh token revokes its session family transactionally. Web requests share a renewal promise; browsers with Web Locks also serialize renewal across tabs and recheck the current session before rotating again. Without Web Locks, simultaneous cross-tab refresh can require reauthentication after replay detection. No browser token is returned in JSON or stored in JavaScript persistence.

Secure defaults use `__Host-algalyst-access`, `__Host-algalyst-refresh`, `__Host-algalyst-device` and `__Host-algalyst-csrf`, HttpOnly, SameSite=Strict, Path=/ and no Domain. The local-only profile omits `__Host-`/Secure. CSRF tokens are obtained from an uncached same-origin JSON bootstrap and returned in `X-CSRF-TOKEN`; the CSRF cookie remains HttpOnly. Tokens rotate on login, renewal, logout and phone change. Backend compression is disabled for these token responses. No permissive CORS or default password login is enabled.

`AUTH_SECRET`, when supplied, must be Base64 encoding of at least 32 random bytes, stored outside source control. Otherwise local/disabled mode uses an ephemeral process key: pending challenges/rate buckets do not survive a restart or cross-instance routing. Session token hashes remain valid across restarts. A real provider deployment must supply a stable shared key and operational configuration before enabling delivery. Real providers need bounded timeouts and sanitized failures behind `OtpDelivery`; no real provider is implemented in this phase.

## Phone changes and retention

A phone change requires a still-active, recent OTP-authenticated session (within 15 minutes of its original login), a challenge bound to that user/session, and proof of the new number. Refreshing a session does not count as fresh OTP proof. Verification updates the same user UUID/version, preserves its audit/history reference, revokes every old session and issues a fresh session for the current browser. Existing other-user ownership produces a safe conflict; accounts are never merged automatically.

Audit snapshots retain only the safe redacted/lifecycle metadata allowed by P03, never OTPs or token hashes/values. Session and phone-change audit events share the mutation transaction. Technical cleanup runs every 15 minutes, at most 500 rows per table per pass: expired/consumed challenges and expired/revoked sessions are removed after 24 hours; expired rate buckets are removed. Refresh hashes remain until their session is removed, bounding replay-detection history to session lifetime plus cleanup delay. Users and permanent history are never cleanup targets.

Security configuration follows the official [Spring Security CSRF guidance](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) and [Spring Boot security customization](https://docs.spring.io/spring-boot/reference/web/spring-security.html). Spring Boot 4.2.0 manages Spring Security 7.2.0; dependencies remain aligned with the pinned BOM.

## Troubleshooting local OTP limits

The 60-second resend cooldown is separate from the hourly request caps (5 per phone, 20 per IP, 10 per device). Those caps reset at the next UTC hour, so waiting 60 seconds does not clear an exhausted hourly bucket. Cooldown failures return `OTP_COOLDOWN`; hourly phone-only failures return `PHONE_RATE_LIMITED`, while IP/device failures return `RATE_LIMITED`. Both return a `Retry-After` header in seconds. The browser shows the remaining delay and disables requests for the affected number while waiting, including when the first request was blocked. Editing the phone allows another number during `OTP_COOLDOWN` or `PHONE_RATE_LIMITED`; switching back retains the countdown. IP/device `RATE_LIMITED` waits apply across numbers. Verifying a code already received remains available. Retries rejected during cooldown do not consume hourly send quota.

For the default **local synthetic development database only**, clear previously accumulated technical rate counters from the repository root when resetting a test run:

```powershell
docker compose exec -T postgres psql -U algalyst_local -d algalyst_dev -c "DELETE FROM algalyst.auth_rate_limits;"
```

This resets all local phone/IP/device counters, preserving users, sessions, challenges and history. It does not remove an active 60-second challenge cooldown. Custom database/schema setups need their corresponding local connection. Restart the backend after code changes and reload the browser before retrying. Keep hourly limits enforced in deployed environments.

## Scheduled cleanup and deterministic tests

Background scheduling is enabled by default. The isolated authentication and actual-application database HTTP test contexts set `algalyst.scheduling.enabled=false` so startup maintenance cannot race fixture truncation or schema teardown. The system clock bean and all application services remain available. Cleanup behavior is exercised explicitly by the controlled PostgreSQL tests, including bounded batches and retention of permanent history. Scheduler configuration tests cover both default-on application behavior and disabled scheduling with the clock retained. Normal local/deployed applications keep scheduling enabled.
