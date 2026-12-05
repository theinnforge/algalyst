# Coding standards

Read when writing or refactoring code. The goal is understandable, maintainable behavior with little unnecessary complexity.

## Design and readability

- Give functions, components, and classes one coherent responsibility. Choose names that express domain meaning and intent.
- Keep functions focused; split code when doing so clarifies responsibilities or enables useful testing. Do not enforce arbitrary file or function line limits.
- Prefer explicit, straightforward control flow. Avoid clever one-liners, deep nesting, unexplained constants, and speculative generalization.
- Reuse existing code before adding another helper. Extract duplication when the shared behavior is stable; do not couple unrelated concepts just because their code looks similar.
- Comments explain decisions, constraints, and surprising behavior. Remove stale comments and dead code; do not narrate obvious syntax.

## SOLID and object-oriented design

- **Single responsibility:** separate domain rules, request handling, persistence, and presentation.
- **Open/closed:** use a clear extension point when variation is required; do not anticipate every possible future feature.
- **Liskov substitution:** implementations must preserve the contracts and expectations of their abstractions.
- **Interface segregation:** expose the capabilities each consumer needs instead of broad interfaces with unrelated methods.
- **Dependency inversion:** isolate external providers and infrastructure behind useful boundaries; inject dependencies where appropriate.
- Encapsulate state and protect invariants. Prefer composition over inheritance. Use polymorphism for actual interchangeable behavior, not as a mandatory pattern.
- Prefer ordinary functions and idiomatic React hooks/components in client code. Do not force class-based OOP into React.

## Language and runtime practices

- Use explicit domain types and strict TypeScript checking. Avoid unchecked casts, non-null assertions, and `any` unless a justified boundary requires them and validates incoming data.
- Follow idiomatic Java and Spring conventions for the currently pinned versions. Use constructor injection; avoid mutable global state and hidden dependencies.
- Validate untrusted inputs at boundaries. Keep authoritative business validation on the server even when clients validate for usability.
- Handle expected failures explicitly. Do not swallow exceptions or expose stack traces or sensitive values to users.
- Use structured, redacted logging with request context. Never log OTPs, tokens, identity documents, or plaintext credentials.
- Follow the repository's configured formatter and naming conventions. Do not manually maintain a competing formatting style.
- Add dependencies only for a concrete benefit; check existing capabilities, compatibility, maintenance, and licensing first.
