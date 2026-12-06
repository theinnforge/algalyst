# Agent instructions

## Start here

- Read this file before changing the repository. These instructions apply throughout it; also follow any applicable nested instructions.
- Treat [algalyst-plan.md](algalyst-plan.md) as the product and architecture specification. Read the sections relevant to the task, not the entire plan by default.
- Follow the user's current instructions. If a task conflicts with the agreed product plan or these guides, surface the conflict and clarify material changes rather than silently changing scope.
- Inspect existing code, configuration, and the working tree first. Preserve unrelated work and never overwrite another contributor's changes.

## Load only what the task needs

The supporting guides live in [docs/ai/](docs/ai/). Read the applicable guides before acting; do not load every guide automatically.

| Task | Guide |
|---|---|
| Write or refactor code | [Coding standards](docs/ai/standards.md) |
| Add modules, change dependencies, APIs, or persistence | [Architecture](docs/ai/architecture.md) |
| Plan and complete development work | [Development workflow](docs/ai/workflow.md) |
| Configure checks, test behavior, or verify completion | [Quality](docs/ai/quality.md) |
| Implement, debug, simplify, or review | Relevant procedure in [Playbooks](docs/ai/playbooks.md) |

## Always apply

- Build the smallest readable solution that satisfies the requirements. Minimal code means less unnecessary complexity, not fewer lines at any cost.
- Respect module boundaries and the agreed stack. Apply SOLID and object-oriented design where they improve the design; do not create abstractions just to name a pattern.
- Enforce permissions on the server, including business/property scope. Protect credentials, identity documents, and personal data.
- Keep changes focused. Do not add dependencies, suppress checks, or restructure unrelated code without a concrete need.
- User version policy: always select the latest stable technologies and dependencies when introducing or updating them, including non-LTS releases. Verify current upstream releases and compatibility, pin exact versions and retain lockfiles. Exclude previews and floating latest tags. Surface compatibility conflicts instead of silently downgrading; keep framework-managed dependencies aligned with their BOM.
- Verify changed behavior with relevant checks and meaningful tests. Never claim a command passed unless it actually ran successfully.
- Complete routine authorized work independently. Ask about unresolved requirements, major design departures, or destructive actions; do not add approval stops to every SDLC stage.
- Finish with what changed, verification results, and any remaining limitations. Never include secrets in reports.

## Current repository stage

P01 backend/web toolchain is complete, with local checks, fault demonstrations, container persistence/privacy, wrapper recovery, all CI jobs and browser recovery verified. Read the [completion report](docs/implementation/reports/P01.md), [current status](docs/implementation/status.md) and [developer setup](docs/development.md). P02 Expo Android scaffolding is present but partial; read its [attempt report](docs/implementation/reports/P02-attempt-01.md) and [Android setup](docs/android.md). Finish its missing dependency/native/device checks before P03. After P02, complete backend/web phases through P55 before the deferred Android feature phases, following the roadmap prerequisites rather than numeric order. No business features exist yet.

Native Android uses the Expo template’s Gradle 9.4.1 and its own supported JDK, selected in `apps/android/native-toolchain.json`. User-requested local reuse accepts the installed Oracle 21.0.2; CI remains pinned to Oracle 26.0.2.1. Backend Java remains 27 via `.java-version`. Do not force the backend runtime onto Android by upgrading Gradle/Kotlin independently of Expo. See [native setup](docs/android.md#install-the-android-build-jdk-once-on-windows); Windows native lint/unit-test task/debug build passed with local Java 21.0.2; native fault, device and hosted CI verification remain pending.

Android compiler policy, explicitly approved 2026-12-06: use Expo’s baseline with `skipLibCheck: true` for declaration files, while preserving strict application-source checking and the Android source-type/strict-null failure gates. See the [P02 amendment](docs/implementation/reports/P02-attempt-01.md#amendment--approved-expo-compiler-baseline-2026-12-06). This exception is scoped to Android.

For agents that do not automatically discover this file, explicitly include “Read AGENTS.md before working” in the task prompt. These Markdown guides provide instructions; configured tools and CI enforce measurable checks.

## Phased implementation

- For planned implementation work, start with [current status](docs/implementation/status.md), the assigned [phase brief](docs/implementation/roadmap.md), and the [execution contract](docs/implementation/README.md#execution-contract).
- Read the preceding phase report and only the relevant specification sections/guides; do not load all earlier reports or all phase briefs.
- Use TDD for testable behavior where practical. Finish the assigned phase with actual verification evidence, a phase report and roadmap/status updates; do not automatically start the next phase.
- After every required AC/check passes, preserve the full outcome, AC text/IDs and verification baseline in the completion report, redirect all brief references, then delete only that completed phase brief under the [cleanup rules](docs/implementation/README.md#completion-cleanup). Retain every phase report or its full history in a user-requested consolidated report, and all partial/blocked/future briefs; validate links before marking complete.
- Phase briefs are plans, not evidence. Preserve partial/blocker details and never mark unavailable required verification as passed. Update the repository-stage note when scaffolding is actually introduced.
