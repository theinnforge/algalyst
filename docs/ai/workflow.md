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
