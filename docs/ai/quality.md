# Quality and verification

Read when configuring checks, testing changes, or verifying completion. Product acceptance scenarios are in [app plan section 23](../../algalyst-plan.md#23-testing-and-acceptance-criteria); consult the relevant scenarios rather than repeating them here.

## Required during initial app setup

- Select the latest stable compatible tooling for the approved Java baseline, web TypeScript, and React Native; use the version policy in AGENTS.md. Commit the appropriate dependency lockfiles and build wrappers.
- Configure consistent formatters, lint/static analysis, strict TypeScript checks, builds, and test runners for the applicable projects.
- Document exact local commands alongside the project setup. Expose reproducible check commands that also run in CI; do not describe nonexistent scripts as working commands.
- Configure CI on pull requests and main-branch updates. Required checks must fail on formatting violations, lint/static analysis violations, type errors, build failures, and test failures. Add relevant checks as each project is introduced.
- Use test credentials and synthetic data. Keep secrets outside version control and isolate tests from production services.

## Choosing meaningful verification

- Test observable behavior and invariants, not private implementation details or mocked copies of the same logic.
- Use unit tests for domain rules and integration tests for authorization, database constraints, transaction behavior, migrations, and provider adapters where relevant.
- Add regression coverage for bug fixes. For UI behavior changes, cover meaningful interaction and failure states; smoke-test affected critical journeys on the appropriate platform.
- Include cross-business/property denial, invalid input, duplicates, concurrency, and provider failures when the changed operation can encounter them.
- Test schema changes against a clean database and an upgrade from the previous supported schema. Verify destructive changes and recovery separately before production use.
- Follow the plan's end-to-end, recovery, and performance acceptance requirements before launch. Passing unit tests alone does not establish release readiness.

## Completion criteria

- Changed behavior satisfies the task and relevant plan acceptance criteria.
- Relevant formatting, lint/static analysis, type, build, and test checks pass. Start with focused checks; run broader required checks before completion when available.
- New code introduces no lint or formatting violations. Address related existing issues when necessary; report unrelated failures without expanding scope silently.
- Do not invent tests for prose-only edits or trivial changes where checking the result is sufficient. For documentation, verify links and consistency.
- If a check cannot run, name it and explain why. Missing tooling or external access is a limitation, not a passing result.
