# Requirement coverage

[Roadmap](roadmap.md) · [Specification](../../algalyst-plan.md)

This is an ownership index, not test evidence. Unfinished phase owners link to briefs; after completion, redirect their links to the preserved completion report without changing requirement ownership. See [completion cleanup](README.md#completion-cleanup). Phase reports record results and actual test entry points. For feature pairs, the listed backend/web owner establishes the behavior and the corresponding deferred Android phase verifies native parity after the backend/web track; both are required before P57. Execution prerequisites follow the roadmap rather than numeric adjacency. Foundations and release phases are single phases.

## Product and cross-cutting requirements

| Source | Responsibility | Phase owners |
|---|---|---|
| [§2](../../algalyst-plan.md#2-product-boundaries) | Included release scope; excluded features stay excluded | [P60 — Pilot readiness and rollout runbook](phases/P60.md) |
| [§3](../../algalyst-plan.md#3-business-property-and-identity-model) | Hierarchy, identity and context selection | [P04 — OTP identity and sessions — backend and web](phases/P04.md); [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md); [P33 — Employees and property assignments — backend and web](phases/P33.md); [P20 — Admission and resident views — backend and web](phases/P20.md) |
| [§4](../../algalyst-plan.md#4-roles-and-permissions) | Role matrix, ownership protection and explicit scoped support | [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md); [P55 — History and platform operations screens — backend and web](phases/P55.md); [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| [§5](../../algalyst-plan.md#5-authentication-and-registration) | OTP/session security and verified identity | [P04 — OTP identity and sessions — backend and web](phases/P04.md) |
| [§5](../../algalyst-plan.md#5-authentication-and-registration) | QR, configurable fields, versioned forms and private documents | [P16 — Private documents and versioned forms — backend and web](phases/P16.md); [P18 — Resident applications and review — backend and web](phases/P18.md) |
| [§5](../../algalyst-plan.md#5-authentication-and-registration) | Review/correction, admission and permitted profile updates | [P18 — Resident applications and review — backend and web](phases/P18.md); [P20 — Admission and resident views — backend and web](phases/P20.md) |
| [§6](../../algalyst-plan.md#6-floors-rooms-beds-and-occupancy) | Structure, availability and reservation/maintenance timeline | [P12 — Property accommodation structure — backend and web](phases/P12.md); [P14 — Availability, reservations and maintenance — backend and web](phases/P14.md) |
| [§6](../../algalyst-plan.md#6-floors-rooms-beds-and-occupancy) | Transfers, notice, checkout and returning-resident history | [P20 — Admission and resident views — backend and web](phases/P20.md); [P22 — Transfers, notice and checkout — backend and web](phases/P22.md) |
| [§7](../../algalyst-plan.md#7-rent-and-deposit-management) | Monthly charges, rates, generation and immutable deposit | [P20 — Admission and resident views — backend and web](phases/P20.md); [P24 — Monthly rent generation and corrections — backend and web](phases/P24.md) |
| [§7](../../algalyst-plan.md#7-rent-and-deposit-management) | Payment-state workflow, duplicate protection and historical totals | [P26 — Rent submission, verification and reopening — backend and web](phases/P26.md); [P49 — Dashboard and permission-scoped reports — backend and web](phases/P49.md) |
| [§8](../../algalyst-plan.md#8-notifications-and-whatsapp) | Channel policy, templates and delivery callbacks/retries | [P04 — OTP identity and sessions — backend and web](phases/P04.md); [P30 — Messaging jobs, templates and delivery state](phases/P30.md) |
| [§8](../../algalyst-plan.md#8-notifications-and-whatsapp) | Grouped rent reminders and dispatch eligibility | [P31 — Rent reminders and administrator controls — backend and web](phases/P31.md) |
| [§8](../../algalyst-plan.md#8-notifications-and-whatsapp) | Dated meals, preparation, expiry and manual sharing | [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md) |
| [§8](../../algalyst-plan.md#8-notifications-and-whatsapp) | Event feed, audiences, explicit re-notification and independent push | [P45 — Announcements, audiences and push — backend and web](phases/P45.md) |
| [§9](../../algalyst-plan.md#9-incidents) | Incident fields, categories, lifecycle and roommate audience snapshot | [P37 — Incidents, comments and scoped audiences — backend and web](phases/P37.md) |
| [§10](../../algalyst-plan.md#10-cleaning-and-employees) | Employment roles/history and cleaning recurrence/completion | [P33 — Employees and property assignments — backend and web](phases/P33.md); [P35 — Cleaning schedules and occurrences — backend and web](phases/P35.md) |
| [§11](../../algalyst-plan.md#11-expenses-and-assets) | Expense categories/ledger/corrections and quantity-only assets | [P39 — Expense ledger and categories — backend and web](phases/P39.md); [P41 — Room and common-area asset quantities — backend and web](phases/P41.md) |
| [§12](../../algalyst-plan.md#12-wi-fi-credentials) | Encrypted Wi-Fi, room links, active visibility and optional announcement | [P47 — Wi-Fi credentials and change announcements — backend and web](phases/P47.md) |
| [§13](../../algalyst-plan.md#13-platform-subscription) | Property pricing/trial, entitlement/expiry and permitted history/renewal | [P08 — Trial and property-expiry enforcement — backend and web](phases/P08.md); [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) |
| [§13](../../algalyst-plan.md#13-platform-subscription) | Recurring verification, callback ordering, reconciliation, cancellation and prices | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) |
| [§14](../../algalyst-plan.md#14-pages-and-navigation) | Shared login/context/profile/security/error/expired/feed navigation | [P04 — OTP identity and sessions — backend and web](phases/P04.md); [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md); [P08 — Trial and property-expiry enforcement — backend and web](phases/P08.md); [P20 — Admission and resident views — backend and web](phases/P20.md); [P45 — Announcements, audiences and push — backend and web](phases/P45.md) |
| [§14](../../algalyst-plan.md#14-pages-and-navigation) | Platform onboarding/prices/subscriptions/support/audit/health/backup screens | [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md); [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md); [P55 — History and platform operations screens — backend and web](phases/P55.md) |
| [§14](../../algalyst-plan.md#14-pages-and-navigation) | Owner/co-admin property/resident/rent/operations/report/navigation coverage | [P12 — Property accommodation structure — backend and web](phases/P12.md); [P18 — Resident applications and review — backend and web](phases/P18.md); [P20 — Admission and resident views — backend and web](phases/P20.md); [P22 — Transfers, notice and checkout — backend and web](phases/P22.md); [P26 — Rent submission, verification and reopening — backend and web](phases/P26.md); [P33 — Employees and property assignments — backend and web](phases/P33.md); [P35 — Cleaning schedules and occurrences — backend and web](phases/P35.md); [P37 — Incidents, comments and scoped audiences — backend and web](phases/P37.md); [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md); [P45 — Announcements, audiences and push — backend and web](phases/P45.md); [P39 — Expense ledger and categories — backend and web](phases/P39.md); [P41 — Room and common-area asset quantities — backend and web](phases/P41.md); [P47 — Wi-Fi credentials and change announcements — backend and web](phases/P47.md); [P49 — Dashboard and permission-scoped reports — backend and web](phases/P49.md); [P51 — CSV and PDF exports — backend and web](phases/P51.md); [P53 — Import preview and confirmation — backend and web](phases/P53.md); [P55 — History and platform operations screens — backend and web](phases/P55.md) |
| [§14](../../algalyst-plan.md#14-pages-and-navigation) | Employee/resident role navigation, roommate names and history | [P33 — Employees and property assignments — backend and web](phases/P33.md); [P35 — Cleaning schedules and occurrences — backend and web](phases/P35.md); [P20 — Admission and resident views — backend and web](phases/P20.md); [P22 — Transfers, notice and checkout — backend and web](phases/P22.md); [P26 — Rent submission, verification and reopening — backend and web](phases/P26.md); [P37 — Incidents, comments and scoped audiences — backend and web](phases/P37.md); [P47 — Wi-Fi credentials and change announcements — backend and web](phases/P47.md); [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md); [P45 — Announcements, audiences and push — backend and web](phases/P45.md); [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| [§15](../../algalyst-plan.md#15-dashboard-and-reports) | Eleven dashboard cards, scope/date filters and eight report families | [P49 — Dashboard and permission-scoped reports — backend and web](phases/P49.md) |
| [§15](../../algalyst-plan.md#15-dashboard-and-reports) | CSV/PDF exports and four preview-confirm import types | [P51 — CSV and PDF exports — backend and web](phases/P51.md); [P53 — Import preview and confirmation — backend and web](phases/P53.md) |
| [§16](../../algalyst-plan.md#16-technical-architecture) | Pinned stack, modular monolith and shared client contracts | [P01 — Backend and web toolchain](reports/P01.md); [P02 — Android and shared-package toolchain](reports/P02.md); [P03 — Persistence, API and audit foundations](reports/P03.md) |
| [§17](../../algalyst-plan.md#17-sql-data-model) | SQL conventions, constraints, migrations and scoped module tables | [P03 — Persistence, API and audit foundations](reports/P03.md); [P12 — Property accommodation structure — backend and web](phases/P12.md); [P20 — Admission and resident views — backend and web](phases/P20.md); [P24 — Monthly rent generation and corrections — backend and web](phases/P24.md); [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md); [P33 — Employees and property assignments — backend and web](phases/P33.md); [P35 — Cleaning schedules and occurrences — backend and web](phases/P35.md); [P37 — Incidents, comments and scoped audiences — backend and web](phases/P37.md); [P39 — Expense ledger and categories — backend and web](phases/P39.md); [P41 — Room and common-area asset quantities — backend and web](phases/P41.md); [P47 — Wi-Fi credentials and change announcements — backend and web](phases/P47.md); [P30 — Messaging jobs, templates and delivery state](phases/P30.md); [P53 — Import preview and confirmation — backend and web](phases/P53.md) |
| [§18](../../algalyst-plan.md#18-nosql-model-and-cross-database-consistency) | All four content projections, immutable SQL revisions and rebuild/fallback | [P10 — Content revisions and reliable projection](phases/P10.md); [P16 — Private documents and versioned forms — backend and web](phases/P16.md); [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md); [P30 — Messaging jobs, templates and delivery state](phases/P30.md); [P45 — Announcements, audiences and push — backend and web](phases/P45.md); [P58 — Actual-artifact recovery drill](phases/P58.md) |
| [§19](../../algalyst-plan.md#19-api-contracts) | REST/OpenAPI, safe errors, pagination, version/idempotency and private downloads | [P03 — Persistence, API and audit foundations](reports/P03.md); [P16 — Private documents and versioned forms — backend and web](phases/P16.md); [P20 — Admission and resident views — backend and web](phases/P20.md); [P26 — Rent submission, verification and reopening — backend and web](phases/P26.md); [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md); [P53 — Import preview and confirmation — backend and web](phases/P53.md) |
| [§20](../../algalyst-plan.md#20-security-audit-and-retention) | HTTPS, secrets, DB roles, private files, encryption and upload safety | [P03 — Persistence, API and audit foundations](reports/P03.md); [P04 — OTP identity and sessions — backend and web](phases/P04.md); [P16 — Private documents and versioned forms — backend and web](phases/P16.md); [P47 — Wi-Fi credentials and change announcements — backend and web](phases/P47.md); [P11 — Staging, monitoring and backup baseline](phases/P11.md); [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| [§20](../../algalyst-plan.md#20-security-audit-and-retention) | Permanent transactional history, archival, privileged access and bounded technical retention | [P03 — Persistence, API and audit foundations](reports/P03.md); [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md); [P55 — History and platform operations screens — backend and web](phases/P55.md); [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| [§21](../../algalyst-plan.md#21-aws-deployment-and-scaling) | AWS eligibility/budget/environment separation, Compose/HTTPS and monitoring | [P01 — Backend and web toolchain](reports/P01.md); [P11 — Staging, monitoring and backup baseline](phases/P11.md); [P55 — History and platform operations screens — backend and web](phases/P55.md); [P60 — Pilot readiness and rollout runbook](phases/P60.md) |
| [§21](../../algalyst-plan.md#21-aws-deployment-and-scaling) | Measured sizing/scaling and multi-instance job safety | [P10 — Content revisions and reliable projection](phases/P10.md); [P24 — Monthly rent generation and corrections — backend and web](phases/P24.md); [P30 — Messaging jobs, templates and delivery state](phases/P30.md); [P35 — Cleaning schedules and occurrences — backend and web](phases/P35.md); [P59 — Load, Android performance and sizing](phases/P59.md) |
| [§22](../../algalyst-plan.md#22-backups-and-recovery) | Backup/log shipping, protected storage, credentials/keys, recovery objectives and drills | [P11 — Staging, monitoring and backup baseline](phases/P11.md); [P58 — Actual-artifact recovery drill](phases/P58.md) |
| [§23](../../algalyst-plan.md#23-testing-and-acceptance-criteria) | All acceptance scenarios with actual evidence before release | [P57 — Cross-platform acceptance and security review](phases/P57.md); [P58 — Actual-artifact recovery drill](phases/P58.md); [P59 — Load, Android performance and sizing](phases/P59.md) |
| [§24](../../algalyst-plan.md#24-development-milestones) | Five milestone boundaries and post-foundation delivery reassessment | [P11 — Staging, monitoring and backup baseline](phases/P11.md); [P22 — Transfers, notice and checkout — backend and web](phases/P22.md); [P60 — Pilot readiness and rollout runbook](phases/P60.md) |
| [§25](../../algalyst-plan.md#25-launch-dependencies-and-checklist) | Live accounts, product-readiness gates, one-property pilot and staged onboarding | [P11 — Staging, monitoring and backup baseline](phases/P11.md); [P57 — Cross-platform acceptance and security review](phases/P57.md); [P58 — Actual-artifact recovery drill](phases/P58.md); [P59 — Load, Android performance and sizing](phases/P59.md); [P60 — Pilot readiness and rollout runbook](phases/P60.md) |
| [§26](../../algalyst-plan.md#26-future-enhancements) | Future enhancements remain outside this release | [P60 — Pilot readiness and rollout runbook](phases/P60.md) |
| [§27](../../algalyst-plan.md#27-remaining-non-blocking-choices) | Provider, domain, eligibility, versions/sizing and retention/tax choices resolved at relevant gates | [P01 — Backend and web toolchain](reports/P01.md); [P04 — OTP identity and sessions — backend and web](phases/P04.md); [P11 — Staging, monitoring and backup baseline](phases/P11.md); [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md); [P57 — Cross-platform acceptance and security review](phases/P57.md); [P59 — Load, Android performance and sizing](phases/P59.md); [P60 — Pilot readiness and rollout runbook](phases/P60.md) |

Sections 1 and 2 define the release baseline; section 24 is implemented by the roadmap structure. Every feature inherits the execution contract’s security, expiry, audit, migration and failure-handling requirements. The future-feature and exclusions rows are boundary checks, not instructions to implement those features.

## Section 23 acceptance ownership

Every bullet in specification section 23 appears below. The release review reconciles feature rows with reports/tests and exercises both clients; recovery/performance rows require the actual environment evidence in their dedicated phases. No row currently claims a pass.

### Isolation and permissions

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| Cross-business and cross-property access denied. | [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Co-admin cannot appoint owners/co-admins. | [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Last owner cannot be removed. | [P06 — Onboarding, memberships and authorization — backend and web](phases/P06.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Employees cannot access unrelated staff/resident records. | [P33 — Employees and property assignments — backend and web](phases/P33.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Roommates cannot view IDs or rent. | [P20 — Admission and resident views — backend and web](phases/P20.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Expired property cannot reveal availability through APIs, reports, or caches. | [P08 — Trial and property-expiry enforcement — backend and web](phases/P08.md); [P49 — Dashboard and permission-scoped reports — backend and web](phases/P49.md); [P51 — CSV and PDF exports — backend and web](phases/P51.md); [P53 — Import preview and confirmation — backend and web](phases/P53.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Subscription renewal remains accessible while expired. | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |

### Registration

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| Static QR reaches the correct property. | [P18 — Resident applications and review — backend and web](phases/P18.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| SMS OTP and WhatsApp fallback work. | [P04 — OTP identity and sessions — backend and web](phases/P04.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Optional fields are respected. | [P16 — Private documents and versioned forms — backend and web](phases/P16.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Custom form versions preserve old submissions. | [P16 — Private documents and versioned forms — backend and web](phases/P16.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Rejection, correction, and resubmission work. | [P18 — Resident applications and review — backend and web](phases/P18.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Concurrent approval cannot double-assign a bed. | [P20 — Admission and resident views — backend and web](phases/P20.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Government documents remain private. | [P16 — Private documents and versioned forms — backend and web](phases/P16.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |

### Occupancy

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| Overlapping reservation/admission/maintenance fails. | [P14 — Availability, reservations and maintenance — backend and web](phases/P14.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Adjacent stays are allowed. | [P14 — Availability, reservations and maintenance — backend and web](phases/P14.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Transfer history remains intact. | [P22 — Transfers, notice and checkout — backend and web](phases/P22.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Property transfer uses separate stays. | [P22 — Transfers, notice and checkout — backend and web](phases/P22.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Checkout revokes credentials immediately. | [P47 — Wi-Fi credentials and change announcements — backend and web](phases/P47.md); [P22 — Transfers, notice and checkout — backend and web](phases/P22.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Returning residents retain earlier history. | [P20 — Admission and resident views — backend and web](phases/P20.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |

### Rent

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| One record per stay/month. | [P24 — Monthly rent generation and corrections — backend and web](phases/P24.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Initial charges and monthly rate changes behave correctly. | [P24 — Monthly rent generation and corrections — backend and web](phases/P24.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Deposit cannot change after admission. | [P20 — Admission and resident views — backend and web](phases/P20.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Resident mark stops reminders. | [P31 — Rent reminders and administrator controls — backend and web](phases/P31.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Administrator direct mark completes payment. | [P26 — Rent submission, verification and reopening — backend and web](phases/P26.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Reopening requires comment and resumes eligibility. | [P31 — Rent reminders and administrator controls — backend and web](phases/P31.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Concurrent marks and duplicate requests do not duplicate transitions. | [P26 — Rent submission, verification and reopening — backend and web](phases/P26.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Amount/date reports distinguish billing month from confirmation month. | [P49 — Dashboard and permission-scoped reports — backend and web](phases/P49.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |

### Notifications

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| Exactly three configured meal preparations per day. | [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Optional meal sharing requires a destination. | [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Expired meals are not sent later. | [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Sharing initiation is not labeled delivered. | [P43 — Meals, preparation and manual sharing — backend and web](phases/P43.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Rent reminders skip pending/paid records. | [P31 — Rent reminders and administrator controls — backend and web](phases/P31.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Late provider callbacks do not corrupt delivery state. | [P30 — Messaging jobs, templates and delivery state](phases/P30.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Event push and announcement feed work independently. | [P45 — Announcements, audiences and push — backend and web](phases/P45.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Provider failure does not block normal app use. | [P30 — Messaging jobs, templates and delivery state](phases/P30.md); [P45 — Announcements, audiences and push — backend and web](phases/P45.md); [P04 — OTP identity and sessions — backend and web](phases/P04.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |

### Operations

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| Cleaner sees and completes only assigned tasks. | [P35 — Cleaning schedules and occurrences — backend and web](phases/P35.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Schedule edits preserve history. | [P35 — Cleaning schedules and occurrences — backend and web](phases/P35.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Incident category changes preserve prior incidents. | [P37 — Incidents, comments and scoped audiences — backend and web](phases/P37.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Reporter can reopen own incident. | [P37 — Incidents, comments and scoped audiences — backend and web](phases/P37.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Expenses are administrator-only. | [P39 — Expense ledger and categories — backend and web](phases/P39.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Asset quantities remain nonnegative. | [P41 — Room and common-area asset quantities — backend and web](phases/P41.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Room and common-area assets stay separate. | [P41 — Room and common-area asset quantities — backend and web](phases/P41.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |

### Subscriptions

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| Three-calendar-month trial. | [P08 — Trial and property-expiry enforcement — backend and web](phases/P08.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| One subscription per property. | [P08 — Trial and property-expiry enforcement — backend and web](phases/P08.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Mandate authentication does not incorrectly grant paid time. | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Verified payment restores access automatically. | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Duplicate/out-of-order callbacks are safe. | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Failed renewal expires access at the correct time. | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Cancellation preserves already-paid access. | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |
| Price edits do not silently change existing mandates. | [P28 — Recurring subscriptions and verified payments — backend and web](phases/P28.md) | [P57 — Cross-platform acceptance and security review](phases/P57.md) |

### Recovery and performance

| Required scenario | Primary phase | Final evidence gate |
|---|---|---|
| Restore staging from actual backup artifacts. | [P58 — Actual-artifact recovery drill](phases/P58.md) | [P58 — Actual-artifact recovery drill](phases/P58.md) |
| Measure the 30-minute recovery target. | [P58 — Actual-artifact recovery drill](phases/P58.md) | [P58 — Actual-artifact recovery drill](phases/P58.md) |
| Verify audit/history completeness after restoration. | [P58 — Actual-artifact recovery drill](phases/P58.md) | [P58 — Actual-artifact recovery drill](phases/P58.md) |
| Load-test the actual 4 GB candidate. | [P59 — Load, Android performance and sizing](phases/P59.md) | [P59 — Load, Android performance and sizing](phases/P59.md) |
| Initial test scenario: 100 registered residents and 20 concurrent ordinary users. | [P59 — Load, Android performance and sizing](phases/P59.md) | [P59 — Load, Android performance and sizing](phases/P59.md) |
| Target p95 under one second for ordinary reads and two seconds for internal writes, excluding uploads and external providers. | [P59 — Load, Android performance and sizing](phases/P59.md) | [P59 — Load, Android performance and sizing](phases/P59.md) |
| Measure Android startup, poor-network errors, and reconnection behavior. | [P59 — Load, Android performance and sizing](phases/P59.md) | [P59 — Load, Android performance and sizing](phases/P59.md) |
| Do not launch if memory exhaustion or backup failures remain unresolved. | [P59 — Load, Android performance and sizing](phases/P59.md) | [P59 — Load, Android performance and sizing](phases/P59.md) |

## Evidence reconciliation

At P57, attach test/report references to functional/security scenarios (or link a maintained evidence table), record unresolved failures, and leave P58/P59 rows explicitly pending. At their dedicated gates, add actual recovery/performance evidence; P60 requires every release scenario to be satisfied. Android startup/reconnection and actual-server load results belong to performance; backup restoration belongs to recovery. Live-provider approval and pilot evidence belong to launch readiness. A coverage assignment alone never satisfies an acceptance gate.
