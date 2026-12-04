# Task playbooks

Read only the procedure relevant to the task. These are portable Markdown guides, not installed agent skills. Apply the workflow and relevant standards alongside them.

## Implement a feature

1. Locate the requirement and acceptance scenarios in the app plan. Inspect nearby code and reuse established patterns.
2. Identify the domain module, authorization scope, contract, data changes, and client impact. Clarify material gaps before choosing new product behavior.
3. Implement the smallest complete behavior across the affected layers. Include loading/error states, server validation, and audit behavior where required.
4. Add meaningful tests, run relevant configured checks, and review the diff. Report results and remaining limitations.

## Fix a bug

1. Establish expected versus actual behavior and reproduce the failure when possible. Inspect logs safely and trace the underlying cause.
2. Add regression coverage when practical, demonstrating the failure before the fix. If reproduction or automated coverage is unavailable, explain the limitation and use a focused verification procedure.
3. Fix the cause with a scoped change. Check related inputs, permission boundaries, and failure paths without broad unrelated refactoring.
4. Run the regression and relevant checks. Report the cause, correction, and verification.

## Simplify code

1. Identify concrete complexity: duplicate business rules, unnecessary indirection, dead code, excessive state, or difficult control flow.
2. Preserve public behavior, authorization, error semantics, and required audit effects. Keep existing tests useful; add coverage only for a meaningful uncovered risk.
3. Prefer direct code, cohesive functions, and existing utilities. Avoid compressed expressions, arbitrary line targets, and a new abstraction that merely moves complexity elsewhere.
4. Compare readability and responsibilities before and after. Run relevant checks and explain what became simpler; fewer lines alone is not evidence of improvement.

## Review a change

1. Read the task, relevant requirements, and diff. Trace affected call paths and contracts.
2. Prioritize correctness, authorization/isolation, data integrity, concurrency, failure handling, and compatibility. Then assess maintainability and test coverage.
3. Verify important findings against code or checks. Cite a location, concrete scenario, and consequence; distinguish confirmed defects from questions.
4. Report actionable findings by severity, then verification gaps. If no defects are found, say so without implying untested behavior was verified. Do not edit code unless requested.
