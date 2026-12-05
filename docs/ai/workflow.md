# Development workflow

Use this workflow for development tasks. Scale the ceremony to the change; routine work does not need approval at each step.

1. **Understand:** inspect the working tree, applicable instructions, relevant plan sections, existing implementation, and configured commands. Identify the desired behavior and acceptance criteria. Ask only about material unknowns that inspection cannot resolve.
2. **Plan:** outline the smallest coherent change for nontrivial tasks. Consider affected boundaries, contracts, data, permissions, failure cases, and verification. Routine implementation choices can proceed autonomously; clarify scope changes, major design departures, and destructive actions first.
3. **Implement:** follow the coding and architecture guides. Complete a coherent, reviewable behavior change. Preserve unrelated work; avoid cleanup outside the task. Keep documentation and contracts aligned with behavior.
4. **Verify:** use the quality guide. Test relevant success and failure behavior, run configured checks, and inspect the final diff for accidental edits, sensitive data, and missing requirements. Fix issues caused by the change.
5. **Report:** state what changed, which checks ran and their results, and remaining blockers or limitations. Distinguish verified results from assumptions and unrun checks.

## Working agreements

- Follow the active environment's permissions and execution mode. Authorization to edit does not automatically authorize production deployment, destructive migration, publication, or external messaging.
- Do not stop at a proposal when implementation is authorized; carry the task through verification within its agreed scope.
- If blocked, explain the concrete obstacle and continue independent useful work when possible. Do not disguise partial completion as success.
- Never hide failures by deleting tests, weakening permissions, disabling checks, or adding broad exclusions.
- Keep progress updates short and useful during longer work. Avoid repetitive status narration.
- Read targeted sections and search code before loading large files. Link to established decisions rather than copying them into new documents.

## Planned implementation phases

For roadmap work, follow the [phase execution contract](../implementation/README.md#execution-contract), the assigned [brief](../implementation/roadmap.md), [status](../implementation/status.md) and predecessor report. Use a fresh session per focused phase and load additional history only when a dependency requires it.

For testable rules, permissions, state changes and regressions, observe a meaningful failing test before implementation, then implement and refactor with passing checks. Document justified exceptions for setup, visual or external integration work. Record actual results using the [report template](../implementation/report-template.md); update the roadmap and status after each attempt and stop at the phase boundary unless asked to continue. Only after all required ACs/checks pass, preserve the full outcome, acceptance criteria and verification in the completion report, redirect references and delete only the completed brief under the [cleanup rules](../implementation/README.md#completion-cleanup). Retain all reports and unfinished briefs, and validate links before marking complete.
