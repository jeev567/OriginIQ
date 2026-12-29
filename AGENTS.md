# OriginIQ engineering instructions

This is the OriginIQ monorepo; only change the requested component. Preserve existing work and LICENSE. Backend, frontend, tracker and infrastructure must be independently buildable and independently deployable. Use feature branches and PRs (do not merge or deploy without explicit authorization).

## Backend
- Java 21, Spring Boot, Gradle. Structure packages as controller, model/entity, model/dto/request, model/dto/response, model/enums, service, service/impl, repository, config, exception, filter, security, strategy, util; add packages only when needed.
- Controllers delegate orchestration to service interfaces; use constructor injection and service-layer transactions. Keep persistence out of controllers. Return DTOs, not database rows/entities. Favor cohesive modules over premature microservices. Apply Strategy, Adapter, and other patterns only when useful.
- PostgreSQL with Flyway versioned migrations. Parameterize SQL. Include tenant/site ownership predicates and enforce ownership with authenticated identity, not client-provided account IDs.
- SLF4J structured, parameterized logs; production JSON, correlation IDs, meaningful business operation logs and aggregated metrics. Do not log credentials, tokens, IPs, referrers, request bodies, sensitive paths or payment data. Do not log every event at INFO.
- Validate untrusted input, constrain request sizes, fail closed on inactive subscription, avoid raw personal data and never fingerprint visitors. Preserve consent and retention.
- JUnit tests and real PostgreSQL integration tests for new behavior, including cross-tenant authorization and invalid input. Keep migrations, API contracts, and runbooks synchronized.

## Frontend (future)
- React, TypeScript strict mode, Vite, feature-based structure, reusable accessible components; centralized typed API client; use TanStack Query for server state. Favor composable UI and consistent loading, empty, and error states. No secrets in the browser. Include tests and frontend lint/type checks.

## Tracker (future)
- Framework-independent TypeScript compiled into lightweight JavaScript. Consent before collection/storage. Website-scoped IDs, versioned batches, idempotent event IDs, bounded retries and buffers, heartbeat, best-effort exit, SPA navigation, no sensitive URLs or form fields. Failure must not affect the host site.

## Infrastructure (future)
- Terraform modules and separate environment state, least privilege, OIDC CI credentials, encryption, private data plane, structured logs/metrics, budgets, backups, tagging, validation, and explicit review of plan before apply. Design for scale; provision for demand. No cloud resources without authorization.
