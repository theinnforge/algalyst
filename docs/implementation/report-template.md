# PXX — Phase title — attempt NN

- **Date:** YYYY-MM-DD
- **Outcome:** complete / partial / blocked
- **Original brief path:** repository-relative path as plain text/code; source commit if already available
- **Active brief:** link only while the phase is incomplete; remove this link on completion and preserve the path above
- **Previous attempt:** link, or none
- **Code reference:** commit if available; otherwise changed paths and relevant working-tree context

## Phase outcome and interfaces

Preserve the brief's outcome, interface contract and relevant specification links here before deleting it. Describe delivered observable behavior and material scope boundaries. Include dependencies and external release gates needed to interpret completion. Do not create a commit just to populate provenance.

## Delivered and acceptance results

Preserve **every original AC ID and its full criterion text**, with passed, failed or pending and concise evidence. Record agreed criterion changes and their reasons explicitly; do not discard requirements to claim completion. Do not mark an entire feature complete when only one client or the backend is verified. A complete report replaces the deleted brief as the acceptance baseline; an AC number without its text is insufficient.

| Criterion and full requirement | Result | Evidence or remaining work |
|---|---|---|
| AC1 — copy the full criterion from the brief | passed / failed / pending | Test/path or concrete observation |

## Verification

Preserve **every required verification item** from the brief and applicable quality gates, mapping each to observed evidence. Record what each command/procedure checks. Do not keep only the commands that passed.

| Required verification item | Exact command or manual procedure | Observed result | Evidence |
|---|---|---|---|
| Full required check/scenario | Command actually executed, including working directory | passed / failed / not run | Test entry point, short result or evidence link |

State the meaningful red-test failure observed before implementation and subsequent green result, or why TDD was unsuitable. Include required configured checks and applicable clean-install/upgrade, authorization, concurrency and client smoke evidence. Distinguish real provider/device/staging results from adapters/local simulation. Name missing tools/access and required unrun checks explicitly; they are not passes. A missing required check leaves the phase partial/blocked and its brief in place.

## Interfaces and decisions

Link changed OpenAPI operations, migrations, shared types, relevant code/tests and exact command documentation. Record only new decisions or deviations needed by later phases; link earlier decisions instead of copying them. Exclude secrets, tokens, OTPs, personal data and plaintext credentials.

## Remaining work and next handoff

List incomplete ACs, known defects, external gates and concrete continuation steps. Identify the next eligible phase or state why this phase must resume. State the few entry points/reports the next session needs. Confirm roadmap/status updates. Do not automatically commit, launch or start another phase.

## Completion cleanup

For a complete phase only, follow the [completion cleanup rules](README.md#completion-cleanup). When saving this template under `reports/`, adjust that link to `../README.md#completion-cleanup` and all other relative links to their actual destinations.

Record: full outcome/AC/verification baseline preserved; repository references redirected to this report; original brief deleted; all other phase reports and incomplete briefs retained; local links/fragments and successor handoff checked. Identify any known external issue/PR link updates and whether they were authorized and completed. Partial/blocked reports instead state that the brief was retained. Do not claim cleanup steps ran unless they actually did.
