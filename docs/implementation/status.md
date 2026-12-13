# Current implementation status

[Roadmap](roadmap.md) · [Execution contract](README.md#execution-contract)

- **Stage:** P01–P03 complete. P03 persistence/API/audit foundations are verified; no business features exist yet.
- **Next eligible phase:** [P04 — OTP identity and sessions — backend and web](phases/P04.md), not started. Read the [P03 completion report](reports/P03.md), [foundation contracts/setup](../backend-foundations.md), current OpenAPI and migrations before beginning.
- **Delivered:** Flyway V1/V2, separate application/migration roles, explicit global/business/property scopes, UUID/paise/UTC/Kolkata conventions, request IDs, safe API errors/pages, optimistic conflicts, transactional retry replay and permanent redacted version/archive history.
- **Verification:** saved Windows Surefire reports confirm 20/20 Java tests, zero errors/skips. User-confirmed Maven verification, backend deliberate-fault gates and full root npm checks passed after the recorded assertion and line-ending fixes. The user confirmed all hosted CI jobs pass for the submitted implementation. No CI run URL or independently inspected hosted SHA was supplied; hosted evidence is explicitly user-reported.
- **Evidence:** implementation commit `6d95434`; full criteria/results in the completion report and preserved [attempt history](reports/P03.md#historical-attempt-01-and-amendments). Initial agent-side WSL/runtime blockers and observed failures remain historical, not hidden.
- **Cleanup:** P03 brief references redirected to its completion record; only its completed brief removed. All future briefs and historical reports remain. Final local links/fragments and diff checks are recorded in the completion report.
- **Sequence:** continue backend/web through P55, then deferred Android phases and P57–P60. Custom-native device launch/package/storage/deep-link/network-policy checks remain explicitly assigned to P57. OTP/session cleanup is implemented with P04's tables; P11 configures bounded log retention. No P04 code, merge, push or deployment is included in this closeout.

## External dependencies

P01 Java/Node/container tooling and package access are verified in the completion report. The later-phase dependencies below remain **unverified**, not confirmed absent. P11 tracks operational readiness; prerequisite phases check what they actually need. Keep credentials outside these documents.

| Dependency                                                                             | Needed by                                               |
| -------------------------------------------------------------------------------------- | ------------------------------------------------------- |
| Custom-native device/package/deep-link/network-policy verification                     | P57                                                     |
| SMS/WhatsApp provider choice and test credentials; live sender/templates               | Authentication, messaging; live approval before release |
| AWS eligibility/paid-plan readiness, region, budget, domain/HTTPS and isolated storage | Staging; production before launch                       |
| Private storage, file scanning and recovery credentials/keys                           | Documents, backups and recovery drill                   |
| Razorpay test/live account and recurring activation                                    | Subscription integration; live approval before release  |
| Web/Android push credentials and Google Play account                                   | Push and distribution                                   |
| Privacy/identity-document retention review, tax configuration and support contact      | Public release                                          |
| Authorized candidate-server load window, replacement staging and pilot rollout         | Performance, recovery and pilot                         |
