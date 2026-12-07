# Stretch goals

Optional, unordered, **not part of v1**. Only pick these up after milestones M0–M6 are done and deployed. Each one should
get a short written proposal (what, why, rough approach) before implementation.

## UTM passthrough

Per Destination, a toggle that appends `utm_source=<link code>` (and e.g. `utm_medium=shortlink`) to the destination URL
on redirect, so analytics on the destination side can also see the channel. Must handle destination URLs that already
contain a query string or fragment correctly.

## Scheduled switching

Schedule a bulk move ("move all links from A to B at 2027-03-01 23:00 Europe/Zurich"), so the switch after an event
happens without anyone being awake. Needs: storing pending schedules, a scheduler, a way to see and cancel them, and a
decision on what happens if the app is down at the scheduled time.

## Approximate unique visitors

Count unique visitors per day **without** storing personal data: hash `(IP + User-Agent + daily salt)`, where the salt
is random, kept only in memory, and replaced every day. Only the hash is stored, so visitors cannot be recognised
across days. Must keep R-PRIV-1 intact — think it through and write down why it is still anonymous before building it.

## CSV export

Export raw clicks (timestamp, link code, destination name, device class) for the currently filtered range.

## Per-link destination override

A "special link" that ignores bulk moves and keeps its own destination — e.g. `/screen` for the billboard pointing to a
page that only exists for that medium. The data model already allows it (each link references its own destination);
what's missing is a flag that excludes it from bulk moves, and clear UI for it.

## Login brute-force protection

Rate limit or progressively delay failed login attempts.

## Audit log

Record admin changes (who/when/what: destination URL edits, bulk moves, printed flag changes) and show them in the
dashboard — useful to answer "why did the posters go to the wrong page last weekend?".
