# n4-url-shortener

Short, permanent links (and QR codes) for event marketing.

Posters, Instagram, TikTok, Snapchat, a rented digital billboard — each channel gets its own short link like
`ft.nvier.ch/ig` or `ft.nvier.ch/poster`. Every link redirects instantly to wherever we currently want people to go
(today: the pretix ticket shop; after the event: a countdown, a recordings page, …). We count clicks per channel,
**anonymously**, to see which channel brings the most traffic.

The redirect target is configurable at any time from a small admin dashboard — printed links never have to change.

## Status

This repository currently contains **only the specification**. The implementation is built step by step following
the milestones.

| Document                                       | What's in it                                                                              |
| ---------------------------------------------- | ----------------------------------------------------------------------------------------- |
| [docs/requirements.md](docs/requirements.md)   | Domain model, business rules, features with acceptance criteria — **the source of truth** |
| [docs/architecture.md](docs/architecture.md)   | Tech stack, how the pieces fit together, technical gotchas                                |
| [docs/milestones.md](docs/milestones.md)       | Ordered build plan — start here when implementing                                         |
| [docs/deployment.md](docs/deployment.md)       | Docker image, Compose file, nginx, environment variables, backups                         |
| [docs/stretch-goals.md](docs/stretch-goals.md) | Optional ideas, explicitly **out of scope** for v1                                        |

## Stack at a glance

- **Backend:** Java 25, Spring Boot 4, Maven, Spring Data JPA, Flyway, JUnit 5 — database of your choice
- **Frontend:** Vite + React + TypeScript (admin dashboard only)
- **Delivery:** one Docker image published to `ghcr.io`, run with Docker Compose behind an existing nginx reverse proxy

## Repository layout

```
.
├── backend/          Spring Boot application (redirects, API, serves the built admin UI)
├── frontend/         Vite + React + TypeScript admin dashboard
├── docs/             Specification and guidance
├── Dockerfile        (to be written — milestone M6)
├── docker-compose.yml(to be written — milestone M6)
└── .github/workflows (to be written — milestones M0 and M6)
```

## Running locally

### Prerequisites

- Java 25
- Node.js 24 and npm
- PostgreSQL 19

### 1. Start PostgreSQL

Start the PostgreSQL server using the service controls for your operating system.

### 2. Create a local database and user

Connect to PostgreSQL as an administrator using pgAdmin or `psql`, then run these commands once. Replace the example
password with a local development password:

```sql
CREATE ROLE urlshortener WITH LOGIN PASSWORD 'replace-with-a-local-password';
CREATE DATABASE urlshortener OWNER urlshortener;
```

### 3. Start the backend

In a terminal, set the connection variables and start the backend from `backend/`:

```bash
cd backend
export SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/urlshortener'
export SPRING_DATASOURCE_USERNAME='urlshortener'
export SPRING_DATASOURCE_PASSWORD='replace-with-a-local-password'
./mvnw spring-boot:run
```

Use the same password you set for the `urlshortener` database user. The backend starts at `http://localhost:8080`.
Keep this terminal open while using the frontend.

### 4. Start the frontend

Open a second terminal and run:

```bash
cd frontend
npm ci
npm run dev
```

Open the URL printed by Vite, usually `http://localhost:5173/admin/`. The Vite development server proxies `/api`
requests to the backend at `http://localhost:8080`.

### 5. Run checks

With PostgreSQL running and the backend connection variables set in the terminal, run from `backend/`:

```bash
./mvnw verify
```

Run the frontend production build from `frontend/`:

```bash
npm run build
```

The frontend build is written to `frontend/dist/`.

Stop the backend and frontend with `Ctrl+C` in their respective terminals. Stop PostgreSQL separately using your
installation's service controls.

## How to work on this

1. Read [requirements.md](docs/requirements.md) fully once.
2. Work through [milestones.md](docs/milestones.md) in order.
   can trace what is covered.
3. The docs fix **what** must happen. **How** (endpoint design, package structure, schema details, libraries for QR
   codes, charts and UI) is your decision. Everything that is not specified in [requirements.md](docs/requirements.md) is your call.
4. Have fun!
