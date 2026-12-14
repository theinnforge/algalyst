# Phased implementation

[Roadmap](roadmap.md) · [Current status](status.md) · [Requirement coverage](coverage.md) · [Report template](report-template.md)

The [product specification](../../algalyst-plan.md) defines behavior and the [AI guides](../ai/) define standards. These documents organize execution without replacing either source. Each unfinished phase has a detailed brief; a brief is an instruction, never proof of completion. After verified completion, its report preserves the acceptance baseline and replaces the deleted brief as the handoff record.

## Start a fresh session

Use this prompt, replacing the phase ID:

```text
Read AGENTS.md before working. Implement phase P02 using
docs/implementation/README.md, docs/implementation/status.md,
docs/implementation/roadmap.md and docs/implementation/phases/P02.md.
Read its predecessor report and only relevant specification sections,
standards and code. Inspect the working tree and preserve unrelated changes.
Use TDD for testable behavior where practical. Complete the phase's acceptance
criteria and required verification, then write a truthful phase report and
update roadmap.md and status.md. After verified completion, preserve the
acceptance baseline in the report, redirect references and delete only this
phase brief using the completion cleanup rules. Keep partial/blocked briefs.
Stop at the phase boundary; do not start the next phase automatically.
```

Replace both occurrences of P02. For continuation, name the partial phase and its latest report. Starting a session does not authorize production deployment, external messaging or billable provisioning.

## Execution contract

1. **Read and reconcile:** inspect the working tree, status, phase brief, immediate predecessor report, relevant specification subsections and applicable guides. Confirm dependencies against actual code/results. Reports guide navigation; code, contracts and observed checks establish facts.
2. **Locate and plan:** search for the relevant module, migrations, OpenAPI, client and tests. Use established patterns. List the current phase's ACs and minimum verification. Do not reload unrelated modules or the entire specification.
3. **Test and implement:** for domain rules, permissions, transitions and regressions, add a meaningful failing test, observe the intended failure, implement and refactor while green. A missing import or broken environment is not proof of the intended behavioral failure. For infrastructure, external setup and visual behavior, use meaningful integration/smoke/manual checks and explain TDD exceptions.
4. **Verify:** start focused, then run required configured format/lint/static/type/build/test checks for affected projects and shared consumers. Test actual PostgreSQL constraints, transactions and migration clean-install/upgrade behavior where relevant. Use synthetic data. Review the final diff and update contracts/docs. Do not weaken checks to pass.
5. **Report and hand off:** write the report, link it from the roadmap and update status. Mark complete only when all required ACs and checks pass. An Android phase requires real emulator/device evidence for its required smoke journey; an unavailable check is not a pass. Explicit user exception for P02 (2026-12-06): custom-native device launch/isolation/network-policy checks move to P57 after the app is fully built. P02 closure still requires its remaining setup/check/CI gates; deferred device checks are not passed. For a complete phase, follow [completion cleanup](#completion-cleanup) to preserve the acceptance baseline, redirect references and delete only its brief. Retain partial/blocked briefs. Stop after this phase unless the user explicitly asks for more.

All feature phases inherit server-side role/business/property/relationship checks, subscription expiry policy, request/error conventions, transactional audit/history, optimistic conflicts, private-file handling and idempotency where specified. Test applicable denial, invalid input, duplicate/concurrent request and provider-failure behavior as features arrive. Do not postpone these invariants to the release review.

Backend/web phases update OpenAPI and shared types together. Their deferred Android counterpart consumes the verified contract and reconciles it with the current API at implementation time. Shared changes must preserve existing clients or update and verify affected consumers in the same phase. A phase's detailed behavior remains subject to the authoritative specification; raise material conflicts rather than silently changing scope.

## Phase boundaries and dependencies

Follow the explicit execution order and prerequisite column in the [roadmap](roadmap.md#execution-order--agreed-2026-12-06), not numeric phase order. User decision, 2026-12-06: complete P02 Expo setup, then backend/web phases through P55, then deferred Android feature phases, then P57–P60. Each requires its execution predecessor to be complete. Android briefs also name their backend/web contract owner; read that owner’s report and the current contract when resuming. Backend/web phases may proceed without Android feature parity during this track; both clients remain required before cross-platform acceptance and release.

One phase targets one focused outcome, not a promised duration or token count. If inspection shows it will not fit a focused session, split it into numbered follow-ups such as P18a/P18b with explicit AC ownership and dependency links. Update the roadmap, coverage and affected briefs before handoff; do not silently widen scope or discard unfinished ACs. A later brief is detailed upfront but must be reconciled with implemented interfaces. Record material agreed deviations in the affected brief/report; do not duplicate the full product plan.

For a partial phase, a new session resumes the same ID using its retained brief and latest report. For work after completion, read the completion report as the baseline and create an explicit follow-up brief for new scope or regressions instead of recreating the deleted brief. Rerun affected verification and append a dated amendment or new report; preserve previous evidence. Link amendments from the roadmap and keep its completion record discoverable. Do not edit history to hide failures.

## Completion cleanup

Apply this sequence only after **all** phase acceptance criteria and required verification pass. A partial/blocked phase, or P60 awaiting required live rollout evidence, retains its brief. External gates explicitly assigned to a later phase stay tracked there and do not become fictional passes.

1. **Save the completion record:** use the report template to preserve the original phase ID/title/path, outcome and interfaces, every acceptance criterion's full text/ID and result, and the full required verification checklist with observed results and evidence. Keep source specification links, material decisions, dependencies, external gates and next handoff. A bare list of “AC1 passed” cannot replace the brief. Record a source commit if already available; no new commit is required.
2. **Redirect references before deletion:** use the actual completion report path to replace links to the brief in the roadmap (phase and prerequisite columns), coverage matrix, status, successor brief and any other referring repository documents/reports. Adjust relative paths and heading fragments to their real targets. Keep phase IDs and requirement ownership stable. In the completion report, record its original brief path as plain text/code, not a broken or self-referential source link. Earlier partial reports retain their results; replace their brief links with plain-path provenance or the completion report.
3. **Delete only this completed brief:** remove its specific file under `phases/`. Keep the product specification, standards, roadmap, status, coverage, report template, all phase reports, and every unfinished/follow-up brief. Do not remove the phases directory or future briefs.
4. **Validate and finalize:** search for the removed path, resolve every local Markdown link/fragment, check the completion report retains every original AC and required verification item, and confirm no incomplete brief was removed. Historical path mentions may remain as provenance, never as broken links. Record cleanup and link-check results in the report, then mark the roadmap row complete and point status to the next eligible phase.

If interrupted, use the saved report and working tree to finish cleanup without losing evidence. If evidence is incomplete, retain the brief, or restore it from available source history if it was removed prematurely, and report the phase as partial. Record new failures in an amendment rather than rewriting successful historical observations.

The completion report becomes the permanent phase handoff; repository code and actual checks remain the evidence of implementation. Reports are never deleted as part of routine completion cleanup. When the user explicitly requests consolidation, preserve the full reports as historical sections in one phase report, redirect all links to their new sections, validate preserved evidence and links, then remove only the superseded report files. P01, P02 and P03 follow this exception in `reports/P01.md`, `reports/P02.md` and `reports/P03.md`. File deletion is housekeeping; targeted reading remains the context-saving mechanism.

## Keep context and reports small

- Use one fresh session per phase, or resume a partial phase in a fresh session with its report. Context size improves only when reading stays targeted.
- Load status, the current brief, the preceding report and applicable guide/spec sections. Open an earlier report only when it supplies a needed contract, blocker or decision.
- Search by heading or symbol before reading large files. Read the relevant coverage rows, not the whole matrix on each run.
- Keep status around 300 words, excluding compact dependency tables. Keep reports around 500 words plus acceptance/verification tables; preserving the full completion baseline takes priority over the size target. Link lengthy evidence/logs instead of pasting it. Never omit a blocker to meet a size target.
- Record stable decisions, commands and entry points once. Reference them from subsequent reports. Do not copy earlier narrative or code into handoffs.
- Avoid speculative tests, repetitive reviews and broad reruns after already-passing checks unless new changes justify them. Always retain required quality gates.

## Status and evidence

Roadmap states: **not started**, **in progress**, **partial**, **blocked**, **complete**, **deferred** (required work scheduled after the backend/web track). Use **ready for authorized rollout** only as a P60 report outcome when the user has not authorized live rollout; leave actual launch evidence pending. A required external dependency may block completion; continue independent work within the same phase and report what is actually verified. Sandbox tests never establish live provider approval or real recipient delivery.

Name reports `reports/PXX-attempt-NN.md`, incrementing the attempt for continuations. Copy the [template](report-template.md) only when reporting real implementation work. Link the latest attempt in the roadmap; reports link their previous attempt where applicable. Do not commit automatically just to populate an evidence field; record the commit if available, otherwise precise changed paths and working-tree context.

Keep each completed phase’s original acceptance baseline in its completion report even if later amendments change current behavior. The roadmap must keep that completion record reachable. See [completion cleanup](#completion-cleanup) for deleting briefs without breaking handoffs.

The [coverage matrix](coverage.md) assigns requirements and every section 23 scenario to phases. It records ownership, not passed tests. During implementation, report AC outcomes and test entry points; during release, reconcile every scenario with actual evidence. P01 has a verified [completion report](reports/P01.md); its earlier attempt history is preserved in that same file. P02 and P03 are complete; P04 is partial pending verification. Android feature phases remain deferred as recorded in the roadmap.

## Optional GitHub tracking

Use one issue per phase as its milestone approaches. Link the repository brief rather than copying the specification; track ownership, blockers, PR and evidence there. After completion, replace the brief link with the completion report and close the issue when its agreed acceptance is satisfied. Check known external references such as issue bodies before removing the brief when issue access/update is authorized; otherwise record the outstanding external-link update in the handoff. A source-revision permalink is an alternative for historical external links when a commit already exists.

Repository briefs/reports remain the detailed instruction and evidence records. Creating or updating issues is a separate explicitly authorized action; this documentation change creates none.
