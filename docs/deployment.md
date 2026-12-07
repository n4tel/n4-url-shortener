# Deployment

The app runs as a single container, managed by Docker Compose, behind the existing nginx reverse proxy that
terminates TLS for `ft.nvier.ch`.

> The values below are the **target**. The implementer writes the actual `Dockerfile` and `docker-compose.yml` in
> milestone M6; keep this document in sync with them.

## Environment variables

| Variable              | Required | Example               | Purpose                                                      |
| --------------------- | -------- | --------------------- | ------------------------------------------------------------ |
| `ADMIN_USERNAME`      | yes      | `admin`               | Admin login name                                             |
| `ADMIN_PASSWORD`      | yes      | (long random string)  | Admin password — app refuses to start without it             |
| `PUBLIC_BASE_URL`     | yes      | `https://ft.nvier.ch` | Used in the link list and QR codes                           |
| _database connection_ | —        | —                     | _Depends on the chosen database — implementer fills this in_ |

Final names may differ — whatever the implementation uses, document it here.

## docker-compose.yml (target)

Shown without the database. Depending on the chosen engine, add either a volume mount to `app` (embedded database)
or a separate database service with its own volume.

```yaml
services:
  app:
    image: ghcr.io/n4tel/n4-url-shortener:latest # pin to a sha-<commit> tag for controlled deploys / rollbacks
    restart: unless-stopped
    env_file: .env # admin credentials, PUBLIC_BASE_URL, DB settings — never commit this file
    ports:
      - "127.0.0.1:8080:8080" # only reachable by nginx on the host, not from the internet
    healthcheck:
      test: ["CMD", "wget", "-qO-", "http://localhost:8080/actuator/health"] # adjust to what your app provides
      interval: 30s
      timeout: 5s
      retries: 3

  # database: service and/or volumes — added by the implementer
```

## nginx (reverse proxy)

```nginx
server {
    listen 443 ssl;
    http2 on;
    server_name ft.nvier.ch;

    # ssl_certificate / ssl_certificate_key as issued by the existing setup

    location / {
        proxy_pass         http://127.0.0.1:8080;
        proxy_set_header   Host              $host;
        proxy_set_header   X-Forwarded-For   $proxy_add_x_forwarded_for;
        proxy_set_header   X-Forwarded-Proto $scheme;
        proxy_set_header   X-Forwarded-Host  $host;
        proxy_set_header   X-Forwarded-Port  $server_port;
    }
}

server {
    listen 80;
    server_name ft.nvier.ch;
    return 301 https://$host$request_uri;
}
```

The `http → https` 301 above is fine to cache: it only changes the scheme, never the destination. Note that people
typing `ft.nvier.ch/ig` by hand will hit port 80 first — this block must exist.

nginx access logs contain visitor IP addresses. The application itself stores none (R-PRIV-1); if the privacy promise
should hold end-to-end, consider disabling or anonymising access logs for this server block.

## Deploying an update

```bash
docker compose pull
docker compose up -d
```

To roll back, set `image:` to a previous `sha-<commit>` tag and run the same two commands. Flyway migrations only go
forward — a rollback across a schema change needs a database restore (see below).

## Backups

_To be written by the implementer for the chosen database (milestone M6)._ It must cover:

- a command that takes a **consistent backup while the app is running** (copying raw database files of a running
  database is usually not consistent),
- how to restore it — tried at least once,
- a suggestion for running it daily via cron on the host.

Keep a few generations off-server. Always take a backup before deploying a version that contains new migrations.

## Long-term

Printed QR codes outlive this application's development. As long as any poster is out there:

- keep `ft.nvier.ch` DNS pointing at a running instance,
- keep `nvier.ch` registered,
- keep backups — losing the database loses the code → destination mapping.
