# Current implementation status

[Roadmap](roadmap.md) · [Execution contract](README.md#execution-contract)

- **Stage:** P01 — Backend and web toolchain is complete; no business features exist.
- **Active phase:** none. Next eligible: [P02 — Android and shared-package toolchain](phases/P02.md), not started.
- **Completion record:** [P01 consolidated report](reports/P01.md) preserves the full acceptance/verification baseline, evidence and interfaces. Its historical sections preserve failures and successful reruns.
- **Verified:** clean dependency installation; web/shared formatting, lint, types, builds and nine tests; backend verification; real container persistence/privacy and Vite/backend smoke; all web/backend fault demonstrations; Windows wrapper failed-download cleanup/retry; browser failure/restart/Try again recovery.
- **CI:** user confirmed all Foundation checks jobs passed at `f230e3d9fd2da660f92b68accc006071501c8604`. PR/main triggers are configured; the passing PR run is user-reported evidence without a supplied run URL.
- **Latest CI follow-up:** a subsequent integration run failed downloading the wrapper JAR with HTTP 429. Bounded retries/nonempty-download validation are implemented and controlled launcher checks passed; real CI rerun against the fix is pending. See the [P01 amendment](reports/P01.md#amendment--ci-wrapper-download-http-429-2026-12-05).
- **Entry points:** [developer setup](../development.md), [troubleshooting](../troubleshooting.md), `apps/backend`, `apps/web`, `packages/shared`, `compose.yaml` and `.github/workflows/ci.yml`.
- **Decisions:** latest stable compatible releases, exact pins/lockfiles, no previews/floating images; Java baseline 27 with an exact installed-release CI guard.
- **Cleanup:** P01's brief was replaced by its completion record; references, full baseline and report history and all future briefs were validated. P02 was not started.
- **Agent limitations:** WSL cannot execute the required Java/Docker/native Windows toolchain; user-hosted results are identified explicitly. Nothing staged, committed, pushed or merged by the agent.

## External dependencies

P01 Java/Node/container tooling and package access are verified in the completion report. The later-phase dependencies below remain **unverified**, not confirmed absent. P11 tracks operational readiness; prerequisite phases check what they actually need. Keep credentials outside these documents.

| Dependency                                                                             | Needed by                                               |
| -------------------------------------------------------------------------------------- | ------------------------------------------------------- |
| Android dependency compatibility, SDK/native JDK tooling and emulator/device access    | P02                                                     |
| SMS/WhatsApp provider choice and test credentials; live sender/templates               | Authentication, messaging; live approval before release |
| AWS eligibility/paid-plan readiness, region, budget, domain/HTTPS and isolated storage | Staging; production before launch                       |
| Private storage, file scanning and recovery credentials/keys                           | Documents, backups and recovery drill                   |
| Razorpay test/live account and recurring activation                                    | Subscription integration; live approval before release  |
| Web/Android push credentials and Google Play account                                   | Push and distribution                                   |
| Privacy/identity-document retention review, tax configuration and support contact      | Public release                                          |
| Authorized candidate-server load window, replacement staging and pilot rollout         | Performance, recovery and pilot                         |
