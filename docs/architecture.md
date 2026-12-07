# Architecture

How the pieces fit together, and technical pitfalls worth knowing up front. Decisions **not** made here are yours —
document them in your PRs.

## Overview

```
                      ┌────────────────────────────── one Docker image ──────────────────────────────┐
 visitor ──► nginx ──►│ Spring Boot                                                                    │
 (TLS)       (TLS     │   GET /<code>, GET /         → redirect + record click                         │
             termin.) │   /api/**                    → JSON admin API (auth required)                  │
                      │   /admin/**                  → built React app (static files, auth required)   │
                      │   /actuator/health           → health check                                    │
                      └───────────────────────────────────┬────────────────────────────────────────────┘
                                                          │
                                                 database (your choice — see below)
```

A single Spring Boot application serves everything. The React app is built at image build time and copied into the
backend's static resources. There is no separate frontend server in production.

## Stack

| Concern | Choice |
|---|---|
| Language / runtime | Java 25 (LTS) |
| Framework | Spring Boot 4 (Web MVC, Security, Data JPA, Actuator, Validation) |
| Build | Maven (use the Maven wrapper `mvnw`) |
| Database | **Your choice** — see [Database](#database) for the constraints |
| Migrations | Flyway — write SQL migrations by hand; do **not** use Hibernate `ddl-auto` to create or update the schema (set it to `validate` or `none`) |
| Tests | JUnit 5 + Spring Boot test support, against the same database engine as production |
| Frontend | Vite + React + TypeScript |
| QR codes, charts, UI components | Your choice |
| CI / registry | GitHub Actions, `ghcr.io` |

## Repository layout

```
backend/    Maven project (pom.xml, mvnw, src/main/java, src/main/resources/db/migration, src/test/java)
frontend/   Vite project (package.json, src/, vite.config.ts)
docs/
Dockerfile
docker-compose.yml
.github/workflows/
```

Package structure inside the backend is up to you. A layout by feature (`link`, `destination`, `click`, `stats`,
`qr`, `redirect`, `security`) tends to stay easier to navigate than one by layer (`controller`, `service`,
`repository`).

## Request routing

Order matters, because `/<code>` is a catch-all:

1. `/api/**` → admin REST controllers
2. `/admin/**` → React app. Any path under `/admin/` that is not a real file must return `index.html` so client-side
   routing works on page reload (e.g. `/admin/stats`).
3. `/actuator/health` → health
4. `/` and `/{code}` → redirect controller

Configure Vite's `base` as `/admin/` so the built asset URLs live under `/admin/assets/…` and never collide with link
codes.

During development, run the Vite dev server and proxy `/api` to the Spring Boot app (Vite `server.proxy`) so cookies
and CSRF behave like production (same origin, no CORS setup needed).

## Redirect flow

```
GET /Ig  (User-Agent: Mozilla/5.0 (iPhone…))
  → lowercase code → "ig"
  → find active link "ig"            (not found / deleted → use "_direct")
  → destination = link.destination
  → if GET and not a bot: insert Click(now, link, destination, device_class)   ← failures logged, not thrown
  → 302 Location: destination.url, Cache-Control: no-store
```

Keep this path lean: one lookup (link joined with destination) and one insert.

## Database

The database engine is **your decision**. Write down what you chose and why in the M0 pull request. Whatever you
pick must meet these constraints:

- **Relational, supported by both Hibernate and Flyway.** Check whether your choice needs extra dependencies (some
  engines need a separate Flyway module or a community Hibernate dialect).
- **Self-hosted in the Compose setup.** Either embedded in the app container (data in a mounted volume) or as an extra
  service in `docker-compose.yml`. No external managed service.
- **Data survives container restarts and image updates.**
- **Foreign keys and unique constraints are actually enforced.** Some engines need this switched on explicitly — write
  a test proving a foreign key violation is rejected.
- **Concurrent reads and writes work.** The dashboard reads while redirects write clicks. Make sure that doesn't cause
  lock errors at our load (~1,000 redirects/day, bursts possible right after a social media post).
- **It can be backed up while running.** Document the procedure in [deployment.md](deployment.md).
- **Tests run against the same engine** as production, not a different in-memory database. Otherwise engine-specific
  behaviour (constraints, date functions) goes untested.

Things to think about regardless of engine:

- **Timestamps.** Store in UTC. The per-day grouping for statistics must convert to Europe/Zurich correctly — think
  about daylight saving time changes.
- **Uniqueness including soft-deleted rows.** Codes are stored lowercase, so a plain `UNIQUE` constraint (no partial
  index) on the code and on the destination name covers deleted rows too — which is exactly what R-LINK-2 and R-DEST-2
  require.
- **Connection settings** (URL, credentials or file path) come from environment variables.

## Behind a reverse proxy

nginx terminates TLS and forwards plain HTTP to the container. Spring must trust the `X-Forwarded-*` headers
(`server.forward-headers-strategy=native` or `framework`), otherwise:
- it believes requests are `http://`, so `Secure` cookies and generated absolute URLs break,
- redirects to the login page point at the wrong scheme/host.

The public base URL (`https://ft.nvier.ch`) is configured via environment variable and used wherever an absolute short
URL is needed (link list, QR codes). Don't derive it from the incoming request.

## Security notes

- Admin credentials come from environment variables. Store/compare the password safely (e.g. hash it at startup with
  a password encoder; never log it).
- CSRF protection stays **on** for the API. Spring Security's cookie-based CSRF token works well with a React SPA.
- The redirect endpoint is public by design. It never reflects user input into the response other than the
  configured destination URL.
- Destination URLs are validated as absolute `http`/`https` URLs, so no `javascript:` or relative redirects can be stored.
- Consider basic protection against password brute force on login (e.g. a short delay after failed attempts). Nice
  to have, not required.

## Docker image

Multi-stage `Dockerfile` at the repository root:

1. **Frontend stage** — Node image, `npm ci`, `npm run build` → `frontend/dist`
2. **Backend stage** — JDK 25 image, copy `frontend/dist` into the backend's static resources (under the `admin/`
   path), `./mvnw package`
3. **Runtime stage** — JRE 25 image, copy the jar (plus any tools your backup procedure needs), run as a non-root
   user, `EXPOSE 8080`

## CI (GitHub Actions)

- **On pull requests:** build and test backend (`./mvnw verify`) and frontend (type check, lint, tests, build).
- **On push to `main`:** additionally build the Docker image and push to `ghcr.io/<owner>/<repo>` with tags `latest` and
  `sha-<short-commit-sha>`. Use the built-in `GITHUB_TOKEN` with `packages: write` permission. Make the package public
  so the server can pull without credentials.
