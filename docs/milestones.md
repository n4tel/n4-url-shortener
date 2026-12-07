# Milestones

Build in this order. Each milestone ends in something that works and can be reviewed. Open one PR per milestone (or
split a large one into a few PRs). A milestone is done when every **Done when** item is true and CI is green.

Requirement IDs refer to [requirements.md](requirements.md).

---

## M0 — Project skeleton & CI

Set up both projects and the test pipeline, with no features yet.

- Spring Boot 4 / Java 25 / Maven project in `backend/` (with Maven wrapper)
- Choose a database (constraints in [architecture.md](architecture.md#database)) and explain the choice in the PR
- Database + Flyway wired up, with a first migration creating the schema from the domain model (Destination, Link,
  Click) and seeding the `default` destination and the `_direct` link
- Vite + React + TypeScript project in `frontend/`, `base: '/admin/'`, dev proxy for `/api`
- GitHub Actions workflow that builds and tests both on every PR
- Fill in the "Running locally" section of the README

**Done when**
- [ ] `./mvnw verify` passes and runs at least one test that boots the application against the chosen database engine
- [ ] A test proves foreign keys are enforced (inserting a click with a non-existent link fails)
- [ ] `npm run build` produces `frontend/dist`
- [ ] CI runs on a PR and is green
- [ ] Hibernate does not modify the schema; Flyway owns it

---

## M1 — Redirect & click recording

The core value. After this milestone the app is already usable (links managed directly in the DB for now).

Requirements: R-REDIR-1 … R-REDIR-8, R-PRIV-1, R-PRIV-2, R-CLICK-1 … R-CLICK-3, R-NF-2

**Done when**
- [ ] Known code → 302 to its destination with `Cache-Control: no-store`
- [ ] Case-insensitive matching works
- [ ] `/`, unknown codes and soft-deleted codes go through `_direct`
- [ ] Clicks are recorded with link, destination snapshot and device class; nothing else about the visitor is stored
- [ ] Bot user agents and `HEAD` requests are redirected but not counted
- [ ] A failing click insert still results in a redirect (test this, e.g. by simulating a repository failure)
- [ ] Health endpoint is reachable without login
- [ ] Tests cover every bullet above

---

## M2 — Admin authentication & API

The backend half of the dashboard. No UI yet; test via automated tests (and a tool like curl/HTTPie/Bruno).

Requirements: R-AUTH-1 … R-AUTH-3, R-DEST-1 … R-DEST-5, R-LINK-1 … R-LINK-9

Design the REST API yourself. Write a short overview of the endpoints in the PR description (or generate OpenAPI docs).

**Done when**
- [ ] App refuses to start without admin credentials
- [ ] Unauthenticated requests to `/api/**` are rejected; redirects still work without login
- [ ] Login, logout and CSRF work
- [ ] Destination: create / list / edit URL / soft delete, with: immutable name, unique name incl. deleted, delete
      blocked while links point to it, URL validation
- [ ] Link: create / list / edit / soft delete, with: code format + reserved codes, unique code incl. deleted, printed
      rules enforced in the backend, `_direct` protections
- [ ] Bulk move A → B runs in one transaction and includes `_direct`
- [ ] Every business rule has a test that hits the API (not only unit tests of a service)

---

## M3 — Admin UI: destinations & links

The frontend for M2.

Requirements: R-AUTH-3 (login form, logout), R-DEST-1 … R-DEST-5, R-LINK-1 … R-LINK-9, R-NF-5

**Done when**
- [ ] Login page; unauthenticated users are sent there; logout works
- [ ] Destinations page: list, create, edit URL (with the hint from R-DEST-4), delete (with a clear error when blocked)
- [ ] Links page: list with copy-to-clipboard short URL, create, edit, delete
- [ ] Confirmation dialogs for setting and clearing `printed`, and for the bulk move
- [ ] Backend validation errors are shown to the user in a readable way
- [ ] Reloading any `/admin/...` page works when served from the Spring Boot app (not only in the Vite dev server)
- [ ] Usable on a phone-sized screen

---

## M4 — QR codes

Requirements: R-QR-1 … R-QR-6

**Done when**
- [ ] Backend generates SVG and PNG QR codes for a link's short URL with error correction level H and a 4-module quiet
      zone
- [ ] SVG is a real vector image (no embedded bitmap)
- [ ] PNG is at least 1024×1024
- [ ] Links page offers a preview plus both downloads with proper file names
- [ ] Tested: generated codes decode back to `https://ft.nvier.ch/<code>` (decode in a test, don't just eyeball it)
- [ ] Manually verified: scanning the printed SVG and the PNG with a phone opens the right page

---

## M5 — Statistics

Requirements: R-STAT-1 … R-STAT-6

**Done when**
- [ ] API endpoint(s) return aggregated data for: clicks per link, clicks per day (optionally per link), device split
- [ ] Date range and destination filters apply to all three
- [ ] Days are grouped in Europe/Zurich time; days without clicks are returned as 0
- [ ] Aggregation happens in SQL
- [ ] Stats page with the three charts and filters
- [ ] Tested with seeded click data, including a click just before and just after midnight Zurich time, and across a
      daylight saving time change

---

## M6 — Packaging & delivery

Requirements: R-NF-3, see [architecture.md](architecture.md#docker-image) and [deployment.md](deployment.md)

**Done when**
- [ ] Multi-stage `Dockerfile` builds a single application image containing backend + built frontend, running as
      non-root
- [ ] `docker-compose.yml` starts the app (and the database, if it runs as its own service); data survives
      `docker compose down` / `up`
- [ ] [deployment.md](deployment.md) is completed: environment variables, Compose file, backup and restore procedure
      (and the restore has been tried once)
- [ ] Forwarded headers from nginx are honoured (secure cookies work over HTTPS)
- [ ] CI pushes `latest` and `sha-<commit>` tags to `ghcr.io` on push to `main`
- [ ] Deployed to `ft.nvier.ch` together with the maintainer; a real QR code scanned on a phone shows up in the stats

---

## After v1

See [stretch-goals.md](stretch-goals.md). Pick only after M0–M6 are done and deployed.
