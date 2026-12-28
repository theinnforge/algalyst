# Current implementation status

[Roadmap](roadmap.md) · [Execution contract](README.md#execution-contract)

- **Stage:** P01–P03 complete. P04 OTP identity/session backend and web implementation is **partial until required runtime/browser checks pass**. [Business onboarding APIs](reports/P06.md) are implemented by user-approved exception. The web form and other P06 work remain pending.
- **Business checkpoint:** [P06-01 handoff](reports/P06.md#resume-here) covers 3 implemented operations including health, with 13 remaining. P06-02 is the next planned API pair.
- **Active phase:** [P04](phases/P04.md). Read its [single current report](reports/P04.md), [authentication setup](../authentication.md) and [P03 baseline](reports/P03.md).
- **Implemented:** V3 users/challenges/rate limits/session/refresh tables; canonical phones and stable IDs; five-minute/single-use OTPs, cooldown and attempt limits; phone/IP/device throttles; secure cookie/CSRF protections; rotating/revocable sessions; current-user session management; verified phone changes preserving identity/history; login/security web forms.
- **User decision:** use only the local deterministic delivery adapter now. It is explicit-profile/loopback/fixture-number restricted; default delivery is disabled. Real SMS/WhatsApp provider selection, credentials and live evidence remain release dependencies, not claimed passes.
- **Verification:** latest saved Windows Surefire reports confirm 44/44 Java tests, zero failures/errors/skips. The user confirmed the final Maven verify, root `npm.cmd run check` and backend deliberate-fault gates all pass after starting Docker/PostgreSQL. The phone-specific countdown browser defect is user-confirmed resolved. Earlier WSL/tooling failures remain historical evidence in the single report.
- **Identity service (2026-12-29):** [identity-service](../../services/identity-service/README.md) replaces the original backend process. Linux Maven verification passed 46/46 tests on temporary PostgreSQL 19.0 including scheduling regressions. Backend fault checks and packaged JAR smoke checks passed. See the [P04 report](reports/P04.md).
- **Next verification:** record hosted CI and remaining browser acceptance before closing P04. The business service uses identity GET and POST /api/v1/me/platform-access.
- **Next eligibility:** The exception covers the first two P06 business APIs only. Android P05 stays deferred until after P55. No real messages have been enabled.
- **History:** P03 remains complete at its preserved single report, with prior passing Windows/CI evidence. Initial WSL restrictions do not invalidate that baseline; they also do not establish new P04 passes.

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
