# Requirements

This is the source of truth for **what** the application must do. Every requirement has an ID; reference it in tests
and pull requests.

Words like **must** are binding. Anything not specified here (endpoint shapes, package layout, exact schema, libraries)
is an implementation decision.

---

## 1. Context

We promote events via posters, social media (Instagram, TikTok, Snapchat) and occasionally other media such as a
rented digital billboard. The ticket shop (pretix) has very long URLs. We want:

- short, memorable links that can be printed and turned into QR codes,
- that **never break** once printed,
- whose target can be **switched** (e.g. after the event, to a countdown or recordings page),
- with **anonymous** statistics on which channel brings the traffic.

Expected load: at most ~1,000 visitors per day. One admin. Domain (most likely): `ft.nvier.ch`.

---

## 2. Domain model

```
Destination ──< Link ──< Click >── Destination
```

### Destination

Where visitors end up.

| Field      | Notes                                                                                        |
| ---------- | -------------------------------------------------------------------------------------------- |
| name       | Unique, **immutable** after creation. Human-readable, e.g. `Tickets 2026`, `Countdown 2027`. |
| url        | Absolute `http`/`https` URL. Editable.                                                       |
| deleted_at | Soft delete marker (null = active).                                                          |

### Link

A short code that is published on one channel.

| Field       | Notes                                                                             |
| ----------- | --------------------------------------------------------------------------------- |
| code        | The path segment, e.g. `ig` in `ft.nvier.ch/ig`. Unique.                          |
| label       | Free text describing the channel, e.g. `Instagram bio`, `A2 posters city centre`. |
| printed     | Whether this link has been published on physical or otherwise unchangeable media. |
| destination | **Required** reference to a Destination.                                          |
| deleted_at  | Soft delete marker.                                                               |

### Click

One counted redirect. Append-only — clicks are never updated or deleted.

| Field        | Notes                                                                         |
| ------------ | ----------------------------------------------------------------------------- |
| timestamp    | When the redirect happened (store in UTC).                                    |
| link         | The Link that was hit.                                                        |
| destination  | The Destination the link pointed to **at that moment** (not looked up later). |
| device_class | One of `mobile`, `tablet`, `desktop`, `other`.                                |

Click references Link and Destination with real foreign keys. Because Links and Destinations are only ever soft
deleted, click history is never orphaned.

### System link `_direct`

A Link with code `_direct` and label `Direct / unknown` that **must** be created by a database migration, together
with an initial Destination (e.g. name `default`, URL `https://nvier.ch`). It catches everything that does not match an
active link (see R-REDIR-3). The underscore guarantees it can never collide with a user-chosen code (R-LINK-1).

---

## 3. Public redirect

**R-REDIR-1 — Redirect a known code.**
`GET ft.nvier.ch/<code>` for an active (non-deleted) link responds with **HTTP 302** and a `Location` header set to
the URL of the link's current Destination.

- Acceptance: `GET /ig` where `ig → Destination "Tickets 2026" (https://petzi.ch/events/…)` returns 302 with exactly that
  `Location`.

**R-REDIR-2 — Case-insensitive matching.**
Codes are matched case-insensitively.

- Acceptance: `/IG`, `/Ig` and `/ig` all behave identically and count as clicks on the same link.

**R-REDIR-3 — Fallback via `_direct`.**
The bare domain (`/`), any unknown code, and any **soft-deleted** code are redirected through the `_direct` link: 302 to
`_direct`'s Destination, counted as a click on `_direct`.

- Acceptance: `GET /`, `GET /doesnotexist`, and `GET /<deleted-code>` all return 302 to `_direct`'s Destination and
  each creates a click on `_direct`.
- The unknown path string itself **must not** be stored anywhere (prevents bots from filling the database).

**R-REDIR-4 — No caching.**
Redirect responses **must** include `Cache-Control: no-store`. Never use 301/308: browsers cache permanent redirects,
which would both break switching destinations and hide clicks from our statistics.

**R-REDIR-5 — No interstitial.**
The redirect is immediate. No landing page, no cookie banner, no "you are being redirected" note.

**R-REDIR-6 — Incoming query strings are ignored.**
Query parameters on the short link (e.g. `?fbclid=…` added by Instagram) are not forwarded to the destination and do
not affect matching.

**R-REDIR-7 — Redirect must not fail because of statistics.**
If recording the click fails, the error is logged and the visitor is still redirected.

**R-REDIR-8 — Reserved paths are not codes.**
Paths used by the application itself (`/admin/**`, `/api/**`, `/actuator/**`, static assets) are never treated as
codes.

---

## 4. Click counting & privacy

**R-PRIV-1 — Anonymous by design.**
The application **must not** store IP addresses, set cookies on visitors, or fingerprint visitors in any way.
Only the fields listed under _Click_ are stored.

- Rationale: with no personal data stored, no consent banner is needed (GDPR / Swiss FADP).

**R-PRIV-2 — Device class.**
`device_class` is derived from the `User-Agent` header into `mobile`, `tablet`, `desktop`, or `other` (missing or
unrecognised). The raw User-Agent **must not** be stored.

**R-CLICK-1 — Only GET counts.**
Only `GET` requests create clicks. `HEAD` requests are redirected but not counted.

**R-CLICK-2 — Bots are redirected but not counted.**
When a link is pasted into a chat or social app, the platform's crawler fetches it to build a preview. These requests
**must** still be redirected but **must not** create clicks. Maintain a list of User-Agent patterns, at least:
`facebookexternalhit`, `Facebot`, `meta-externalagent`, `WhatsApp`, `TelegramBot`, `Slackbot`, `Discordbot`,
`Twitterbot`, `LinkedInBot`, `Googlebot`, `bingbot`, `Applebot`, and generic `bot` / `crawler` / `spider` substrings.

- Acceptance: a GET with `User-Agent: facebookexternalhit/1.1` returns 302 and creates no click.

**R-CLICK-3 — Destination snapshot.**
The click records the Destination the link pointed to at the time of the click. Moving a link later does not change
past clicks.

---

## 5. Admin authentication

**R-AUTH-1 — Single admin.**
There is exactly one admin account. Username and password come from environment variables (see
[deployment.md](deployment.md)). The application **must** refuse to start if they are not set.

**R-AUTH-2 — Everything except redirects is protected.**
The admin UI (`/admin/**`) and the admin API (`/api/**`) require login. The redirect paths and the health endpoint do
not.

**R-AUTH-3 — Session-based login with logout.**
Log in via a login form in the admin UI; the session is kept in a cookie (`HttpOnly`, `Secure` in production,
`SameSite=Lax` or stricter). There is a logout button. State-changing requests must be protected against CSRF.

---

## 6. Admin: Destinations

**R-DEST-1 — List.** Show all active Destinations with name, URL, and the number of active links pointing to each.

**R-DEST-2 — Create.** Name and URL are required. URL must be an absolute `http` or `https` URL. Name must be unique
**across all destinations, including soft-deleted ones** (a name is reserved forever).

**R-DEST-3 — Name is immutable.** After creation the name cannot be changed. The UI does not offer it; the API rejects
it.

**R-DEST-4 — Edit URL.** The URL can be edited. The UI **must** show a hint: _"Edit the URL only to fix a mistake. To
send visitors somewhere new, create a new destination and move links to it — otherwise statistics can't separate the
two periods."_

**R-DEST-5 — Soft delete.** A Destination can be (soft-)deleted only if **no active link** points to it. Otherwise the
request is rejected with a clear message. Deleted destinations disappear from the list but remain in statistics.

---

## 7. Admin: Links

**R-LINK-1 — Code format.** Codes consist of `a-z`, `0-9` and `-`, 1–64 characters, stored lowercase (input is
lowercased). Codes in a reserved list (at least: `admin`, `api`, `actuator`, `health`, `login`, `logout`, `assets`,
`static`) are rejected.

**R-LINK-2 — Code uniqueness forever.** A code must be unique **across all links, including soft-deleted ones**. Once
used, a code is never reused (otherwise two different links would merge in statistics, and a code shared on social
media could silently start pointing somewhere else).

**R-LINK-3 — List.** Show all active links with code, full short URL (`https://ft.nvier.ch/<code>`), label, printed
flag, destination, and total click count. Clicking the short URL copies it to the clipboard.

**R-LINK-4 — Create.** Code, label and destination are required. `printed` defaults to `false`.

**R-LINK-5 — Edit.** Label and destination can always be changed. The code can be changed **only while
`printed = false`**.

**R-LINK-6 — Printed flag.**

- Setting `printed` to `true` requires a confirmation dialog explaining that the code can then no longer be changed or
  deleted.
- Setting it back to `false` is allowed but also requires a confirmation dialog warning that the link may already be
  in circulation.
- While `printed = true`, the backend **must** reject code changes and deletion (not only the UI).

**R-LINK-7 — Soft delete.** Only links with `printed = false` can be deleted. Deleted links disappear from the list,
their code then behaves like an unknown code (R-REDIR-3), and their clicks remain in statistics.

**R-LINK-8 — `_direct` is special.** The `_direct` link is shown in the list (so its destination can be changed) but
cannot be deleted, renamed, or have its printed flag changed.

**R-LINK-9 — Bulk move.** An action _"Move all links from Destination A to Destination B"_ re-points every active link
(including `_direct`) currently pointing to A so it points to B, in a single transaction. The UI shows how many links
will be moved and asks for confirmation. This is **the** way to switch where visitors go after an event.

---

## 8. Admin: QR codes

**R-QR-1 — Per-link QR code.** For each link the dashboard offers a QR code encoding `https://ft.nvier.ch/<code>`.

**R-QR-2 — Formats.** Downloadable as **SVG** (for print and the billboard — must scale without blurring) and **PNG**
(for social media, at least 1024×1024 px).

**R-QR-3 — Error correction level H.** So the code still scans when printed small, partially covered, or with a logo
placed on top.

**R-QR-4 — Quiet zone.** The QR code includes the standard quiet zone (white margin of 4 modules) so it scans reliably
on busy backgrounds.

**R-QR-5 — Generated in the backend.** QR codes are generated by the Java backend. The choice of library is up to the
implementer.

**R-QR-6 — Sensible file names.** Downloads are named like `ft-nvier-ch-<code>.svg`.

---

## 9. Admin: Statistics

All statistics exclude bot traffic (R-CLICK-2) by construction. Day boundaries use the **Europe/Zurich** time zone.

**R-STAT-1 — Date range filter.** A date range (default: last 30 days) applies to every chart below.

**R-STAT-2 — Destination filter.** Optionally restrict all charts to one Destination (including soft-deleted ones, so
past events can still be analysed). Default: all.

**R-STAT-3 — Clicks per link.** Bar chart of click totals per link for the selected range, sorted descending. Includes
`_direct` and soft-deleted links (marked as deleted).

**R-STAT-4 — Clicks over time.** Line chart of clicks per day. Option to split into one line per link. Days without
clicks show as 0, not as gaps.

**R-STAT-5 — Device split.** Share of `mobile` / `tablet` / `desktop` / `other`.

**R-STAT-6 — Aggregation in the database.** Aggregations are computed with SQL queries, not by loading all clicks into
memory.

The charting library is up to the implementer.

---

## 10. Non-functional

**R-NF-1 — Fast redirect.** A redirect should take well under 100 ms server-side under normal load.

**R-NF-2 — Health endpoint.** An unauthenticated health endpoint reports whether the app and database are up, for the
reverse proxy / container health check.

**R-NF-3 — Configuration via environment.** All deployment-specific values (admin credentials, public base URL,
database connection) come from environment variables. No secrets in the repository.

**R-NF-4 — Tests.** Every requirement in sections 3–8 has at least one automated test. Business rules (printed flag,
immutability, uniqueness incl. deleted rows, soft delete constraints, bot filtering) are tested at the backend level —
UI-only enforcement does not count.

**R-NF-5 — Responsive admin UI.** The dashboard is usable on a phone (checking stats on the go is a realistic use).
