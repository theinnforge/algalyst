# Algalyst architecture and feature plan

[Open the API sheet](api-plan.csv) · [Acceptance criteria and dependencies](roadmap.md) · [Verification record](status.md) · [Product specification](../../algalyst-plan.md)

Open the CSV in Excel and filter by **Service**, **Module**, **Feature** or **Status**. Each row is one HTTP operation. Rows with the same work item belong in one change. Read from top to bottom for delivery order. The reference column connects to the existing acceptance criteria, not a separate task per endpoint.

[View Mermaid diagrams for deployment, integrations and module connections](architecture-diagrams.md)

## Runtime inventory

| Component | Current state | Responsibility or planned connection |
| --- | --- | --- |
| React + TypeScript | Authentication UI | HTTPS → Spring MVC under /api/v1. Share contracts and validation with Android. |
| Expo / React Native | Toolchain ready | Same API, feature parity after backend and web through P55. |
| Java 27 / Spring Boot | [identity-service](../../services/identity-service/README.md) owns 13 routes. [business-service](../../services/business-service/README.md) owns health and both platform onboarding routes. Each owns a PostgreSQL database. | Controllers → application transactions → domain rules → persistence and provider adapters. Modules call explicit interfaces. |
| PostgreSQL / Flyway | V1–V3 | Transactional source of truth. Business writes, audit and eventual outbox entries commit together. |
| Scheduled work / MQ | Auth cleanup implemented. No standalone broker planned. | Spring workers with database locking. PostgreSQL outbox_events for projections, notification_jobs and notification_attempts for delivery. |
| MongoDB | Planned | Rebuildable published content. SQL content_versions → outbox → idempotent projection by version. No independent dual writes. |
| Private object storage | Planned | Documents and protected backups. Authorize each short-lived file URL against SQL metadata. |
| SMS / WhatsApp / push | Local OTP fixtures only | Real providers deferred. Separate OTP delivery from scheduled reminders and delivery callbacks. |
| Razorpay | Planned | Property subscriptions only. Verify signed callbacks, deduplicate receipts and reconcile provider state. Resident rent is verified manually. |
| Hosting | Proposed | AWS Lightsail, Mumbai candidate. Docker Compose, HTTPS reverse proxy, web, API and databases. Monitoring and restore checks before rollout. |

## Module and data ownership

Names match the API sheet. All stores below are PostgreSQL unless marked MongoDB. Identity, foundation and business onboarding tables are present today. The foundation row covers shared infrastructure outside the 15 business modules.

| Module | Tables and projections | Other work |
| --- | --- | --- |
| Foundation | idempotency_records | Health, request IDs, errors, retry handling |
| Identity | users, sessions, session_refresh_tokens, otp_challenges, auth_rate_limits | OTP delivery and expiry cleanup |
| Businesses | businesses, business_memberships, properties, onboarding_events | Enrollment, context, support grants and role checks |
| Structure | floors, rooms, beds, common_areas | Scoped labels, archive and restore |
| Admission | resident_applications, application_revisions, document_metadata, resident_profiles | Private files, form versions and atomic admission with Occupancy and Rent |
| Occupancy | stays, bed_allocations, notice_requests | One timeline for reservations, blocks and stays |
| Rent | rent_rates, rent_records, rent_events | Locked monthly generation and corrections |
| Workforce | employee_profiles, employee_properties, cleaning_schedules, cleaning_occurrences | Generate dated assignments |
| Incidents | incident_categories, incidents, incident_comments, incident_audiences | Restrict visibility to authorized audiences |
| Expenses | expense_categories, expenses, asset_types, room_assets, common_area_assets | Private receipts and quantity history |
| Wi-Fi | wifi_networks, room_wifi_links | Encrypted secrets, current-room access |
| Content | content_versions, outbox_events, announcements, announcement_audiences | MongoDB registration_form_versions, meal_entries, announcement_content. Prepare meals three times daily. |
| Messaging | notification_rules, notification_jobs, notification_attempts, device_tokens | MongoDB message_template_versions via Content. Retry and deduplicate deliveries. |
| Subscriptions | subscription_prices, property_subscriptions, subscription_payments, webhook_receipts | Trial, expiry policy and reconciliation |
| Reporting | import_jobs, authorized reads across modules | Dashboard, CSV/PDF, preview and idempotent import |
| Audit | audit_events, record_versions, archive_records | Transactional history and redaction. Search UI comes later. |

## How to deliver a feature

**Keep tracking the authentication evidence gap** in the [current report](reports/P04.md). The sheet distinguishes accepted operations (Verified), existing handlers awaiting acceptance (Implemented), and design proposals (Planned). Future paths and verbs are proposals based on specification §19. The proposed actor column describes the primary caller. Apply the full permission matrix and business/property checks on the server.

**Implemented APIs — Onboard a business.** A platform administrator submits the business, first property and initial owner in one transaction, then reads back the authorized summary. Include the enrollment timestamp and time zone for trial calculation. Verify rollback on invalid owner, duplicate submission, denied non-platform access, audit history and the web form. Next, let the owner select an authorized context. Then deliver membership controls, settings and temporary support grants.

For each subsequent work item, agree request/response examples and errors in OpenAPI, test the behavior, implement migrations and Spring code, then connect the web screen or provider. Check denied scope, stale edits, retries and concurrency where applicable. Use PATCH for editable fields and supported archive/restore state changes. Require idempotency for admission, rent transitions, subscription creation and import confirmation.

Update **Status** and **Evidence** in the CSV with the change. Use In progress while developing, Implemented when wired, and Verified after the applicable checks and acceptance evidence pass. A feature is complete when all its rows and required background work pass. Keep evidence in the linked report. Do not create a report per endpoint.

## Work without a new controller

- Before Structure, complete the trial backfill and read-only enforcement (P08), SQL journal, replay and MongoDB recovery (P10), then staging, monitoring and backup baseline (P11).
- Deliver each module's jobs alongside its APIs. Include concurrency, replay and provider-failure tests. Do not expose maintenance tasks as public endpoints.
- After history and operations, reuse the contracts for the deferred Android sequence. Retain cross-platform security acceptance, recovery drill, load testing and pilot readiness (P57–P60). See the [roadmap](roadmap.md) for the exact gates.
