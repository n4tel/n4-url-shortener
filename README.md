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

_To be filled in by the implementer once milestone 0 is done_ (how to start backend and frontend in dev mode, how to
run the tests, which environment variables are needed).

## How to work on this

1. Read [requirements.md](docs/requirements.md) fully once.
2. Work through [milestones.md](docs/milestones.md) in order.
   can trace what is covered.
3. The docs fix **what** must happen. **How** (endpoint design, package structure, schema details, libraries for QR
   codes, charts and UI) is your decision. Everything that is not specified in [requirements.md](docs/requirements.md) is your call.
4. Have fun!
