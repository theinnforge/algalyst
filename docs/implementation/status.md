# Current implementation status

[Roadmap](roadmap.md) · [Execution contract](README.md#execution-contract)

- **Stage:** planning documentation only; no application scaffolding or feature implementation exists.
- **Active phase:** none.
- **Next eligible phase:** [P01 — Backend and web toolchain](phases/P01.md).
- **Verified capabilities:** product specification, AI standards and detailed implementation documentation are present. No application behavior or implementation checks are verified.
- **Latest implementation report:** none; no phase has run.
- **Known blockers:** none to starting P01. Toolchain/network availability must be inspected during setup.
- **Commands and code entry points:** none established yet. P01/P02 must document actual commands and update this pointer.
- **Working-tree context:** existing edits to the AI guides, AGENTS.md and root README were present when this documentation was added; preserve unrelated changes. Reinspect git status at each session start.

Update this summary after every phase attempt. Include only verified state and unresolved decisions needed by the next phase. The roadmap holds per-phase status; reports hold evidence. After verified phase completion, preserve its acceptance baseline in the report, redirect references and delete only its brief using the [completion cleanup rules](README.md#completion-cleanup). No brief is eligible for deletion yet.

## External dependencies

All entries below are **unverified**, not confirmed absent. P11 tracks operational readiness; prerequisite phases check what they actually need. Keep credentials outside these documents.

| Dependency | Needed by |
|---|---|
| Compatible dependency versions, package access, Java/Node/Android tooling | P01–P02 |
| SMS/WhatsApp provider choice and test credentials; live sender/templates | Authentication, messaging; live approval before release |
| AWS eligibility/paid-plan readiness, region, budget, domain/HTTPS and isolated storage | Staging; production before launch |
| Private storage, file scanning and recovery credentials/keys | Documents, backups and recovery drill |
| Razorpay test/live account and recurring activation | Subscription integration; live approval before release |
| Web/Android push credentials and Google Play account | Push and distribution |
| Privacy/identity-document retention review, tax configuration and support contact | Public release |
| Authorized candidate-server load window, replacement staging and pilot rollout | Performance, recovery and pilot |
