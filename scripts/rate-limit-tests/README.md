# Rate-limit tests

Smoke tests for the backend's per-bucket rate limiting and per-endpoint input validation.

## Run

Backend must be running locally first.

```bash
node scripts/rate-limit-tests/test.mjs
```

Configuration comes from a local `.env` file (gitignored) — copy `.env.example`
to `.env` and fill in `TOKEN=`. Shell-set env vars (`TOKEN=… node …`) override
the file.

`TOKEN` is any valid JWT — sign in to the frontend, then in DevTools console
run `localStorage.getItem('auth.token')` and paste the value into `.env`.
Without `TOKEN`, only the anonymous subset (AUTH bucket + 429 shape) runs.

## What it checks

| Group | Test | Expects |
|---|---|---|
| Validation | `GET /books?size=200` | 400 |
| Validation | `GET /books?size=0` | 400 |
| Validation | `GET /books?page=-1` | 400 |
| Validation | `GET /books?search=<300 chars>` | 400 |
| Validation | `POST /events` with 50-key meta | 400 |
| Validation | `POST /events` with 3 KB meta | 400 |
| Validation | `POST /events` with 250-char route | 400 |
| Buckets | `POST /events` ×65 → first 60 succeed, 61st = 429 | EVENTS_POST 60/min/user |
| Buckets | `GET /books` ×125 → first 120 succeed, 121st = 429 | READS 120/min/user |
| Buckets | `POST /auth/google` ×12 → first 10 = 401 (bad token), 11th = 429 | AUTH 10/min/IP |
| 429 shape | Drained bucket returns `Retry-After` header + `ApiError` JSON | — |

## Caveats

- **Non-idempotent.** Each bucket-exhaustion test drains its bucket. Bucket4j
  refills linearly over 60s, so a back-to-back run will fail until the buckets
  have refilled. Wait a minute, then retry.
- **Anonymous tests share an IP-keyed bucket.** If the backend has been
  hammered by anything else from your IP in the last minute, the AUTH cap
  test may report fewer 401s than expected before the 429.
- **The script uses Node's built-in `fetch`** (Node ≥18). No npm install
  needed.
