# Implementation roadmap

[Execution contract](README.md#execution-contract) · [Current status](status.md) · [Requirement coverage](coverage.md)

P01 is **complete**; all subsequent phases are **not started**. Follow the rows in order; each phase depends on the immediately preceding phase. Web/Android entries are distinct phases. Completion requires the phase’s acceptance criteria and actual evidence, not a checked roadmap row. Unfinished rows link to briefs; completed rows and their prerequisite references link to preserved completion reports after brief cleanup.

External readiness is tracked in [status](status.md#external-dependencies) from the foundation milestone. Live approvals must be obtained before their applicable gates; no production action is implied by this roadmap.

## Milestone 1 — Foundation

| Phase | Outcome | Requires | State | Latest report |
|---|---|---|---|---|
| [P01](reports/P01.md) | Backend and web toolchain | None | complete | [Completion report](reports/P01.md) |
| [P02](phases/P02.md) | Android and shared-package toolchain | [P01](reports/P01.md) | not started | — |
| [P03](phases/P03.md) | Persistence, API and audit foundations | [P02](phases/P02.md) | not started | — |
| [P04](phases/P04.md) | OTP identity and sessions — backend and web | [P03](phases/P03.md) | not started | — |
| [P05](phases/P05.md) | OTP identity and sessions — Android | [P04](phases/P04.md) | not started | — |
| [P06](phases/P06.md) | Onboarding, memberships and authorization — backend and web | [P05](phases/P05.md) | not started | — |
| [P07](phases/P07.md) | Onboarding, memberships and authorization — Android | [P06](phases/P06.md) | not started | — |
| [P08](phases/P08.md) | Trial and property-expiry enforcement — backend and web | [P07](phases/P07.md) | not started | — |
| [P09](phases/P09.md) | Trial and property-expiry enforcement — Android | [P08](phases/P08.md) | not started | — |
| [P10](phases/P10.md) | Content revisions and reliable projection | [P09](phases/P09.md) | not started | — |
| [P11](phases/P11.md) | Staging, monitoring and backup baseline | [P10](phases/P10.md) | not started | — |

## Milestone 2 — Property and resident lifecycle

| Phase | Outcome | Requires | State | Latest report |
|---|---|---|---|---|
| [P12](phases/P12.md) | Property accommodation structure — backend and web | [P11](phases/P11.md) | not started | — |
| [P13](phases/P13.md) | Property accommodation structure — Android | [P12](phases/P12.md) | not started | — |
| [P14](phases/P14.md) | Availability, reservations and maintenance — backend and web | [P13](phases/P13.md) | not started | — |
| [P15](phases/P15.md) | Availability, reservations and maintenance — Android | [P14](phases/P14.md) | not started | — |
| [P16](phases/P16.md) | Private documents and versioned forms — backend and web | [P15](phases/P15.md) | not started | — |
| [P17](phases/P17.md) | Private documents and versioned forms — Android | [P16](phases/P16.md) | not started | — |
| [P18](phases/P18.md) | Resident applications and review — backend and web | [P17](phases/P17.md) | not started | — |
| [P19](phases/P19.md) | Resident applications and review — Android | [P18](phases/P18.md) | not started | — |
| [P20](phases/P20.md) | Admission and resident views — backend and web | [P19](phases/P19.md) | not started | — |
| [P21](phases/P21.md) | Admission and resident views — Android | [P20](phases/P20.md) | not started | — |
| [P22](phases/P22.md) | Transfers, notice and checkout — backend and web | [P21](phases/P21.md) | not started | — |
| [P23](phases/P23.md) | Transfers, notice and checkout — Android | [P22](phases/P22.md) | not started | — |

## Milestone 3 — Rent and subscriptions

| Phase | Outcome | Requires | State | Latest report |
|---|---|---|---|---|
| [P24](phases/P24.md) | Monthly rent generation and corrections — backend and web | [P23](phases/P23.md) | not started | — |
| [P25](phases/P25.md) | Monthly rent generation and corrections — Android | [P24](phases/P24.md) | not started | — |
| [P26](phases/P26.md) | Rent submission, verification and reopening — backend and web | [P25](phases/P25.md) | not started | — |
| [P27](phases/P27.md) | Rent submission, verification and reopening — Android | [P26](phases/P26.md) | not started | — |
| [P28](phases/P28.md) | Recurring subscriptions and verified payments — backend and web | [P27](phases/P27.md) | not started | — |
| [P29](phases/P29.md) | Recurring subscriptions and verified payments — Android | [P28](phases/P28.md) | not started | — |
| [P30](phases/P30.md) | Messaging jobs, templates and delivery state | [P29](phases/P29.md) | not started | — |
| [P31](phases/P31.md) | Rent reminders and administrator controls — backend and web | [P30](phases/P30.md) | not started | — |
| [P32](phases/P32.md) | Rent reminders and administrator controls — Android | [P31](phases/P31.md) | not started | — |

## Milestone 4 — Daily operations

| Phase | Outcome | Requires | State | Latest report |
|---|---|---|---|---|
| [P33](phases/P33.md) | Employees and property assignments — backend and web | [P32](phases/P32.md) | not started | — |
| [P34](phases/P34.md) | Employees and property assignments — Android | [P33](phases/P33.md) | not started | — |
| [P35](phases/P35.md) | Cleaning schedules and occurrences — backend and web | [P34](phases/P34.md) | not started | — |
| [P36](phases/P36.md) | Cleaning schedules and occurrences — Android | [P35](phases/P35.md) | not started | — |
| [P37](phases/P37.md) | Incidents, comments and scoped audiences — backend and web | [P36](phases/P36.md) | not started | — |
| [P38](phases/P38.md) | Incidents, comments and scoped audiences — Android | [P37](phases/P37.md) | not started | — |
| [P39](phases/P39.md) | Expense ledger and categories — backend and web | [P38](phases/P38.md) | not started | — |
| [P40](phases/P40.md) | Expense ledger and categories — Android | [P39](phases/P39.md) | not started | — |
| [P41](phases/P41.md) | Room and common-area asset quantities — backend and web | [P40](phases/P40.md) | not started | — |
| [P42](phases/P42.md) | Room and common-area asset quantities — Android | [P41](phases/P41.md) | not started | — |
| [P43](phases/P43.md) | Meals, preparation and manual sharing — backend and web | [P42](phases/P42.md) | not started | — |
| [P44](phases/P44.md) | Meals, preparation and manual sharing — Android | [P43](phases/P43.md) | not started | — |
| [P45](phases/P45.md) | Announcements, audiences and push — backend and web | [P44](phases/P44.md) | not started | — |
| [P46](phases/P46.md) | Announcements, audiences and push — Android | [P45](phases/P45.md) | not started | — |
| [P47](phases/P47.md) | Wi-Fi credentials and change announcements — backend and web | [P46](phases/P46.md) | not started | — |
| [P48](phases/P48.md) | Wi-Fi credentials and change announcements — Android | [P47](phases/P47.md) | not started | — |

## Milestone 5 — Reporting and release

| Phase | Outcome | Requires | State | Latest report |
|---|---|---|---|---|
| [P49](phases/P49.md) | Dashboard and permission-scoped reports — backend and web | [P48](phases/P48.md) | not started | — |
| [P50](phases/P50.md) | Dashboard and permission-scoped reports — Android | [P49](phases/P49.md) | not started | — |
| [P51](phases/P51.md) | CSV and PDF exports — backend and web | [P50](phases/P50.md) | not started | — |
| [P52](phases/P52.md) | CSV and PDF exports — Android | [P51](phases/P51.md) | not started | — |
| [P53](phases/P53.md) | Import preview and confirmation — backend and web | [P52](phases/P52.md) | not started | — |
| [P54](phases/P54.md) | Import preview and confirmation — Android | [P53](phases/P53.md) | not started | — |
| [P55](phases/P55.md) | History and platform operations screens — backend and web | [P54](phases/P54.md) | not started | — |
| [P56](phases/P56.md) | History and platform operations screens — Android | [P55](phases/P55.md) | not started | — |
| [P57](phases/P57.md) | Cross-platform acceptance and security review | [P56](phases/P56.md) | not started | — |
| [P58](phases/P58.md) | Actual-artifact recovery drill | [P57](phases/P57.md) | not started | — |
| [P59](phases/P59.md) | Load, Android performance and sizing | [P58](phases/P58.md) | not started | — |
| [P60](phases/P60.md) | Pilot readiness and rollout runbook | [P59](phases/P59.md) | not started | — |

## Updating the sequence

After each partial/blocked attempt, update its row and the compact status, link the real report and retain the brief and incomplete ACs. On completion, follow [completion cleanup](README.md#completion-cleanup): preserve the acceptance baseline in the report, redirect links in this roadmap (including successor prerequisite cells), coverage, status and other referring documents, then delete only that phase brief and validate the handoff before marking complete. Keep the completion report reachable even when adding later amendments. For a split, add suffixed phase IDs, update subsequent prerequisites and coverage, and retain original requirement ownership. Do not renumber completed phases.
