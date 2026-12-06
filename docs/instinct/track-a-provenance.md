# Track A: content source provenance check

Adds a weekly check that the external links shipped in the app's content JSON
still work and that reviewed sources are not stale. No app code or asset is changed.

## What it checks
- `app/src/main/assets/c1_repo_bundle.json`, `c1_authentic_readings.json`, `c1_content_sources.json`
- Every `url` and `audioUrl` string, at any depth. Each unique http(s) URL is probed once (HEAD, then GET).
  401, 403 and 429 count as reachable, since sites often block bots.
- Every `verifiedAt` (YYYY-MM-DD) older than 90 days, or not parseable, is flagged.
  Only `c1_authentic_readings.json` carries `verifiedAt` today.

## Run locally
    python3 scripts/verify_content_sources.py
    python3 scripts/verify_content_sources.py --max-age-days 60 --warn-only

Exit code 1 on a stale date or an unreachable URL (`--warn-only` ignores unreachable URLs).

## CI
`.github/workflows/source-check.yml` runs Mondays 05:17 UTC and on manual dispatch.
A red run means a source needs a human look: replace the link or re-verify and update `verifiedAt`.
It is not part of PR gates.
