# OriginIQ backend

Java 21 · Spring Boot 3.5 · Gradle 8.14 · PostgreSQL 16 · Flyway · Spring Security

## Run locally

Requirements: JDK 21, the included Gradle 8.14.3 wrapper (downloads Gradle once), a locally installed PostgreSQL server or Docker Compose for PostgreSQL.

From the repository root, copy `.env.example` to `.env` and replace the password with a local-only value. Start PostgreSQL:

```bash
docker compose up -d postgres
set -a; source .env; set +a
cd backend
./gradlew bootRun --args='--spring.profiles.active=local'
```

For PowerShell, set `$env:DATABASE_PASSWORD` to the same value used by Docker Compose. Set `$env:DATABASE_USER` and `$env:DATABASE_URL` if you changed them. Run `.\gradlew.bat bootRun --args="--spring.profiles.active=local"` from `backend`.

If PostgreSQL is already installed locally, start that instance instead of Docker Compose and set the datasource environment variables as needed (the defaults target `localhost:5432/originiq`). In IntelliJ, set `SPRING_PROFILES_ACTIVE=local` in the application's run configuration.

Check `http://localhost:8080/actuator/health`. With the `local` profile, OpenAPI JSON (`/v3/api-docs`) and Swagger UI (`/swagger-ui/index.html`) are publicly accessible for local development; protected business endpoints still require an authenticated session and write requests retain CSRF protection. Documentation is disabled by default outside the `local` profile. Never activate `local` in production. `local` disables secure cookies for HTTP development only; production requires HTTPS. In deployment use same-origin routing for dashboard/API or explicitly configure DASHBOARD_ORIGIN. Credentials are supplied by environment; never commit .env.

```bash
./gradlew clean build
```

Tests include pure unit tests and Testcontainers integration tests against PostgreSQL. Integration tests skip without Docker; CI checks Docker availability first. No AWS commands are required.

## Authentication

1. GET `/api/v1/auth/csrf` and retain the returned session cookie and CSRF token.
2. POST `/api/v1/auth/register` with JSON email and password (12+ characters, at most 72 UTF-8 bytes) and the CSRF header.
3. POST `/api/v1/auth/login` with form-encoded `email` and `password`, CSRF header and cookie. Success is 204. Save the rotated cookie and **refresh the CSRF token** after login. The frontend should send cookies (`credentials: "include"`).
4. GET `/api/v1/auth/me`; POST `/api/v1/auth/logout` with the current CSRF token to sign out.

Login sessions are persisted with Spring Session JDBC. A browser never receives password hashes or an activation secret.

## API inventory

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | /api/v1/auth/csrf | CSRF token |
| POST | /api/v1/auth/register | Register demo account |
| POST | /api/v1/auth/login | Authenticate |
| POST | /api/v1/auth/logout | End login session |
| GET | /api/v1/auth/me | Current customer |
| GET | /api/v1/billing | Current entitlement and owner-facing payment message |
| GET | /api/v1/analytics/demo | Simulated analytics |
| GET | /api/v1/analytics/demo/sessions | Sample demo session |
| GET | /api/v1/analytics/demo/sessions/{sessionId} | Sample visitor journey |
| POST | /api/v1/websites | Register an origin (active subscription required) |
| GET | /api/v1/websites | Owned websites and script template |
| GET | /api/v1/sdk/config/{siteId} | Public tracking config, origin checked |
| POST | /api/v1/sdk/events/batch | Public, bounded, consent/entitlement/origin-validated events |
| GET | /api/v1/websites/{siteId}/analytics | Acquisition, engagement, pages, and traffic trends |
| GET | /api/v1/websites/{siteId}/sessions | Paginated anonymous sessions |
| GET | /api/v1/websites/{siteId}/sessions/{sessionId} | Session journey |
| GET | /actuator/health | Liveness/dependency health |

See [contract](../docs/API_CONTRACTS.md) for payload and timing rules.

## Local-only entitlement test

Real payment checkout/webhooks have not been chosen or integrated. Accounts start in demo mode; customers cannot change their entitlement via the API. For a **disposable local database only**, register a test account and use psql to seed a paid period: 

```sql
UPDATE subscriptions
SET status = 'ACTIVE', paid_until = now() + interval '30 days', updated_at = now()
WHERE account_id = (SELECT id FROM accounts WHERE email = 'test@example.com');
```

Register an exact origin, including scheme and nondefault port. SDK config and event ingestion check the origin and current entitlement; expired or unpaid accounts stop receiving events. The dashboard can display the billing response; historical analytics remain visible until retention removes them.

The returned installation snippet is a template for the independently developed tracker; `/sdk/v1/tracker.js` is **not yet implemented or hosted**. Use the API contract directly for backend tests. No fake checkout or payment success endpoint is exposed. No automated email delivery yet; the owner-facing billing message is implemented.

## Configuration

| Variable | Purpose |
| --- | --- |
| DATABASE_URL | JDBC connection URL |
| DATABASE_USER / DATABASE_PASSWORD | Database credentials |
| DASHBOARD_ORIGIN | Exact allowed dashboard origin (default http://localhost:5173) |
| SDK_BASE_URL | Future SDK hosting base URL |
| SESSION_COOKIE_SECURE | Secure cookies (true by default) |
| DB_POOL_SIZE | JDBC max connections (default 10) |
| PORT | HTTP port |

Structured JSON logs are default; local profile uses console output. The server generates correlation IDs, emits event processing metrics and avoids raw URLs, passwords, tracking payloads and IPs in logs. Add deployment-tier rate limiting/WAF, verified sender/payment credentials, HTTPS, domain verification and monitoring before accepting internet traffic.
