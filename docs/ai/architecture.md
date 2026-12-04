# Architecture guidance

Read for changes to boundaries, dependencies, APIs, or storage. The authoritative decisions are in [the app plan](../../algalyst-plan.md), especially sections 16–20. This guide explains how to apply them, not a replacement specification.

## Boundaries

- Keep the Spring Boot backend a modular monolith. Group code by the plan's business modules and separate responsibilities within each module; do not begin with microservices or a large global service layer.
- Request handlers translate and validate transport input, invoke application operations, and map responses. Application operations coordinate use cases and transactions; domain code owns business rules; persistence and provider adapters handle infrastructure.
- Modules collaborate through explicit interfaces. Avoid reaching into another module's persistence internals or introducing circular dependencies.
- Keep abstractions proportional to the problem. Do not require an interface, factory, or generic base class for every implementation.

## Clients and contracts

- Use React/TypeScript for web and React Native/TypeScript for Android. Share API types, validation utilities, labels, and formatting where appropriate; retain platform-appropriate UI.
- Keep network access and domain calculations out of presentation components. Model loading, empty, success, and failure states explicitly.
- Follow the versioned REST/OpenAPI contracts in plan section 19. Update contracts and affected clients together when behavior changes.
- Never rely on hidden UI controls for authorization. Validate actor permissions and business/property scope for every server operation.

## Data and integration

- Follow plan section 17 for identifiers, money, dates, constraints, archival, and optimistic concurrency. Use Flyway migrations for SQL schema changes.
- Keep critical operational mutations transactional in PostgreSQL. Follow section 18's SQL revision journal/outbox and MongoDB projection strategy; avoid independent dual writes.
- Enforce invariants with database constraints as well as application checks where appropriate. Make retryable operations and provider callbacks safe against duplicates and concurrency.
- Keep audit history transactional and preserve required prior state. Apply the plan's privacy and access rules to history and file storage too.
- Isolate messaging, payment, and storage providers behind focused adapters. Define timeout and failure behavior; provider outages must not silently corrupt local state.
- Stay within the planned deployment model. Discuss material architecture departures before implementation; document an agreed departure briefly without duplicating the product plan.
