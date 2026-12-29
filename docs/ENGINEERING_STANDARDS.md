# Engineering standards and initial architecture

See root AGENTS.md for required repository conventions.

## Backend foundation

The backend is a modular monolith (Java 21, Spring Boot 3.5, Gradle). REST controllers delegate to service interfaces and implementations. Repositories encapsulate persistence. DTO records and validated inputs are distinct from persisted models. The Strategy interface isolates attribution classification; subscription enforcement is shared by website registration and ingestion. No premature microservice split.

PostgreSQL/Flyway is the system of record. This milestone uses Spring JDBC rather than JPA because explicit parameterized SQL makes atomic PostgreSQL upserts, idempotency, row locking and analytic projections straightforward. Spring Session JDBC stores authentication sessions for horizontal scalability. A later asynchronous queue can replace synchronous ingestion behind TrackingService; do not claim this implementation is load-tested for millions of visitors.

### Data and transaction design

- Accounts own websites and subscriptions; each website has a public UUID. Customer reads are scoped to authenticated account and site.
- Visitor sessions store acquisition source, landing page, first/last observed times. Page views are scoped to website and session. Their entry/exit/heartbeat state is updated monotonically when late events arrive.
- Ingestion takes a shared subscription row lock, then a session row lock; payment deactivation and event writes cannot race past that lock. Event UUIDs unique per website provide deduplication. The request commits atomically before 200; duplicate events do not increment counts/durations. JDBC batches or queue fanout can be added after benchmarking.
- Session retention defaults to 90 days from last observed activity. Bounded deletion uses row locks and cascading foreign keys. Local databases use the same SQL schema as production.
- Authentication uses BCrypt, CSRF protection, HTTP-only cookies, session fixation protection and persistent login sessions. Browser origins are separated between credentialed dashboard and credential-free SDK CORS. Production HTTPS, edge request limits/rate limiting, domain ownership verification and an audit/abuse strategy remain deployment requirements.

### Observability

SLF4J key/value structured JSON logs and generated request correlation IDs. Significant registration operations are INFO; batch successes DEBUG and aggregated by Micrometer (low-cardinality outcomes). No password, token, query, visitor IP, or tracking body logging. Actuator health is public; other management endpoints are not exposed. SQL errors intentionally omit query data. Production dashboards/alerting and structured log forwarding belong to infrastructure work.

### Billing and next stages

The entitlement model includes DEMO, ACTIVE, PAYMENT_PENDING, PAST_DUE, CANCELLED and EXPIRED. Active requires an unexpired paid period. No customer-facing activation endpoint exists. The provider selection and verified/idempotent checkout/webhook adapter will come later; never trust client payment confirmation. The billing endpoint exposes a private owner notification, not a public payment notice on the customer's website. Email reminders, real payment records, subscription management and enforcement of plan limits are not implemented in this milestone.

Future independent projects: React/TypeScript/Vite dashboard, TypeScript-to-vanilla-JS tracker, Terraform AWS infrastructure. CI should use project path filters. Production plans need review, separate remote state, least privilege, backups, limits and cost alarms. No cloud deployment in this PR.

### Testing and release gates

Build, unit tests and Testcontainers PostgreSQL integration tests in backend CI. Before a public launch: configure and validate real payment provider, domain verification, privacy/consent integration, secure production configuration, load/abuse testing, alarms, backup/restore, dependency and container scanning, account recovery/email verification, login rate limiting and retention verification.
