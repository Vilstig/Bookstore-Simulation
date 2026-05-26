#!/usr/bin/env node
// Automated checks for the backend's rate limiting + input-validation rules.
//
// Usage:
//   node scripts/rate-limit-tests/test.mjs
//   API=http://localhost:8080 node scripts/rate-limit-tests/test.mjs
//   TOKEN=eyJ... node scripts/rate-limit-tests/test.mjs
//
// Without TOKEN, only anonymous tests run (the AUTH bucket and validation that
// returns 401 anyway). With TOKEN (any authenticated user's JWT — copy from
// `localStorage['auth.token']` after signing in), the full suite runs.
//
// IMPORTANT: every test that asserts a rate-limit cap *exhausts* its bucket.
// Buckets refill linearly over 60s. Re-running the script back-to-back will
// fail until the buckets refill — that's expected, not a regression.

import { readFileSync, existsSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'

// Minimal .env loader: KEY=VALUE per line, optional surrounding quotes,
// `#` comments. Shell-set env vars take precedence over file values.
function loadDotenv() {
  const envPath = join(dirname(fileURLToPath(import.meta.url)), '.env')
  if (!existsSync(envPath)) return
  for (const raw of readFileSync(envPath, 'utf8').split('\n')) {
    const line = raw.trim()
    if (!line || line.startsWith('#')) continue
    const eq = line.indexOf('=')
    if (eq === -1) continue
    const key = line.slice(0, eq).trim()
    let value = line.slice(eq + 1).trim()
    if ((value.startsWith('"') && value.endsWith('"')) ||
        (value.startsWith("'") && value.endsWith("'"))) {
      value = value.slice(1, -1)
    }
    if (process.env[key] === undefined) process.env[key] = value
  }
}
loadDotenv()

const API = process.env.API || 'http://localhost:8080'
const TOKEN = process.env.TOKEN

let passed = 0
let failed = 0

const reset = '\x1b[0m'
const green = '\x1b[32m'
const red = '\x1b[31m'
const dim = '\x1b[2m'

function pass(name, detail = '') {
  console.log(`  ${green}✓${reset} ${name}${detail ? dim + ' (' + detail + ')' + reset : ''}`)
  passed++
}
function fail(name, why) {
  console.log(`  ${red}✗${reset} ${name} — ${why}`)
  failed++
}
function section(title) {
  console.log(`\n# ${title}`)
}

async function call(path, opts = {}) {
  const res = await fetch(API + path, opts)
  // Drain body to release the socket; we only care about status for most tests.
  await res.text().catch(() => null)
  return res
}

const auth = TOKEN ? { Authorization: 'Bearer ' + TOKEN } : null
const json = (extra = {}) => ({ 'Content-Type': 'application/json', ...extra })

// ---------------------------------------------------------------------------
// Validation tests (Item 1 in the rate-limit plan)
// ---------------------------------------------------------------------------

async function testValidation() {
  section('Input validation')

  if (!auth) {
    console.log(`  ${dim}skipped — set TOKEN env var to run${reset}`)
    return
  }

  // GET /books — pagination + search bounds
  let r = await call('/books?size=200', { headers: auth })
  r.status === 400 ? pass('/books?size=200 → 400') : fail('/books?size=200 → 400', `got ${r.status}`)

  r = await call('/books?size=0', { headers: auth })
  r.status === 400 ? pass('/books?size=0 → 400') : fail('/books?size=0 → 400', `got ${r.status}`)

  r = await call('/books?page=-1', { headers: auth })
  r.status === 400 ? pass('/books?page=-1 → 400') : fail('/books?page=-1 → 400', `got ${r.status}`)

  const longSearch = 'a'.repeat(300)
  r = await call('/books?search=' + encodeURIComponent(longSearch), { headers: auth })
  r.status === 400 ? pass('/books?search=300chars → 400') : fail('/books?search=300chars → 400', `got ${r.status}`)

  // Sanity: a normal call still works
  r = await call('/books?size=10', { headers: auth })
  r.status === 200 ? pass('/books?size=10 → 200') : fail('/books?size=10 → 200', `got ${r.status}`)

  // POST /events — string + meta bounds
  const bigMeta = Object.fromEntries(Array.from({ length: 50 }, (_, i) => ['k' + i, 'v']))
  r = await call('/events', {
    method: 'POST',
    headers: json(auth),
    body: JSON.stringify({ type: 'navigation', meta: bigMeta }),
  })
  r.status === 400 ? pass('POST /events 50-key meta → 400') : fail('POST /events 50-key meta → 400', `got ${r.status}`)

  r = await call('/events', {
    method: 'POST',
    headers: json(auth),
    body: JSON.stringify({ type: 'navigation', meta: { v: 'a'.repeat(3000) } }),
  })
  r.status === 400 ? pass('POST /events 3KB meta → 400') : fail('POST /events 3KB meta → 400', `got ${r.status}`)

  r = await call('/events', {
    method: 'POST',
    headers: json(auth),
    body: JSON.stringify({ type: 'navigation', route: 'r'.repeat(250) }),
  })
  r.status === 400 ? pass('POST /events route=250chars → 400') : fail('POST /events route=250chars → 400', `got ${r.status}`)

  // Sanity: a normal event still posts.
  r = await call('/events', {
    method: 'POST',
    headers: json(auth),
    body: JSON.stringify({ type: 'navigation', route: '/test', meta: { from: 'rate-limit-test' } }),
  })
  r.status === 204 ? pass('POST /events normal → 204') : fail('POST /events normal → 204', `got ${r.status}`)
}

// ---------------------------------------------------------------------------
// Rate-limit buckets (Item 2 in the plan)
// ---------------------------------------------------------------------------

// AUTH: 10/min/IP. Anonymous endpoint. Bad token → 401 normally; once bucket
// is empty, the interceptor short-circuits with 429 *before* the controller.
async function testAuthBucket() {
  section('AUTH bucket — POST /auth/google, 10/min/IP')

  const statuses = []
  for (let i = 0; i < 12; i++) {
    const r = await call('/auth/google', {
      method: 'POST',
      headers: json(),
      body: JSON.stringify({ idToken: 'invalid-' + i }),
    })
    statuses.push(r.status)
  }
  const before = statuses.slice(0, 10)
  const after = statuses.slice(10)
  if (before.every((s) => s === 401) && after.every((s) => s === 429)) {
    pass('first 10 → 401, then 429', statuses.join(','))
  } else {
    fail('AUTH cap not enforced as expected', `statuses=[${statuses.join(',')}]`)
  }
}

// Validation tests share the EVENTS_POST and READS buckets with the bucket
// tests below — the interceptor counts every request, including ones that
// later 400. Plus Bucket4j's continuous refill nudges the count slightly
// upward during a long run. Accept a small tolerance so the assertion stays
// stable instead of hard-coding "exactly 60" / "exactly 120".
const TOLERANCE = 10

// EVENTS_POST: 60/min/user. Authenticated.
async function testEventsBucket() {
  section('EVENTS_POST bucket — POST /events, 60/min/user')

  if (!auth) {
    console.log(`  ${dim}skipped — set TOKEN env var to run${reset}`)
    return
  }

  let firstLimitedAt = -1
  let lastSuccessAt = -1
  for (let i = 0; i < 65; i++) {
    const r = await call('/events', {
      method: 'POST',
      headers: json(auth),
      body: JSON.stringify({ type: 'navigation', route: '/rl-test/' + i }),
    })
    if (r.status === 204) lastSuccessAt = i
    else if (r.status === 429 && firstLimitedAt === -1) firstLimitedAt = i
  }
  const cap = 60
  const okWindow = firstLimitedAt >= cap - TOLERANCE && firstLimitedAt <= cap
  if (okWindow && lastSuccessAt === firstLimitedAt - 1) {
    pass(`cap enforced near ${cap}`, `first 429 at ${firstLimitedAt}`)
  } else {
    fail('EVENTS_POST cap not enforced as expected',
         `firstLimitedAt=${firstLimitedAt}, lastSuccessAt=${lastSuccessAt} (expected first 429 in [${cap - TOLERANCE}, ${cap}])`)
  }
}

// READS: 120/min/user. Authenticated.
async function testReadsBucket() {
  section('READS bucket — GET /books, 120/min/user')

  if (!auth) {
    console.log(`  ${dim}skipped — set TOKEN env var to run${reset}`)
    return
  }

  let firstLimitedAt = -1
  let lastSuccessAt = -1
  for (let i = 0; i < 125; i++) {
    const r = await call('/books?size=1', { headers: auth })
    if (r.status === 200) lastSuccessAt = i
    else if (r.status === 429 && firstLimitedAt === -1) firstLimitedAt = i
  }
  const cap = 120
  const okWindow = firstLimitedAt >= cap - TOLERANCE && firstLimitedAt <= cap
  if (okWindow && lastSuccessAt === firstLimitedAt - 1) {
    pass(`cap enforced near ${cap}`, `first 429 at ${firstLimitedAt}`)
  } else {
    fail('READS cap not enforced as expected',
         `firstLimitedAt=${firstLimitedAt}, lastSuccessAt=${lastSuccessAt} (expected first 429 in [${cap - TOLERANCE}, ${cap}])`)
  }
}

// 429 response shape: must include Retry-After header and ApiError JSON body.
async function test429Shape() {
  section('429 response shape')

  // Trigger one 429 from the AUTH bucket, then probe.
  // (AUTH bucket is already drained from testAuthBucket; this just reads one.)
  const r = await fetch(API + '/auth/google', {
    method: 'POST',
    headers: json(),
    body: JSON.stringify({ idToken: 'probe' }),
  })
  if (r.status !== 429) {
    fail('expected 429 from drained AUTH bucket', `got ${r.status}`)
    return
  }
  const retryAfter = r.headers.get('retry-after')
  if (retryAfter && Number(retryAfter) > 0) {
    pass('Retry-After header present', `${retryAfter}s`)
  } else {
    fail('Retry-After header', `value="${retryAfter}"`)
  }
  try {
    const body = await r.json()
    if (body.status === 429 && body.error && body.message && body.timestamp && body.path) {
      pass('ApiError body shape')
    } else {
      fail('ApiError body shape', JSON.stringify(body))
    }
  } catch (e) {
    fail('ApiError body parse', e.message)
  }
}

// ---------------------------------------------------------------------------

async function main() {
  console.log(`Rate-limit tests against ${API}`)
  if (!auth) console.log(`${dim}No TOKEN env set — anonymous-only subset will run${reset}`)

  // Validation first; uses just a handful of READS, leaves headroom.
  await testValidation()

  // Bucket exhaustion tests next; after these the corresponding buckets are
  // drained for ~60s. Order doesn't matter functionally — buckets are
  // independent — but running AUTH first exhausts an entire 10-token budget
  // that's shared with any anonymous endpoint.
  await testEventsBucket()
  await testReadsBucket()
  await testAuthBucket()
  await test429Shape()

  console.log()
  console.log(`${passed} passed, ${failed} failed`)
  if (failed > 0 && passed > 0) {
    console.log(`${dim}note: rate-limit tests are non-idempotent. If you just ran them,${reset}`)
    console.log(`${dim}wait 60s for buckets to refill before retrying.${reset}`)
  }
  process.exit(failed === 0 ? 0 : 1)
}

main().catch((err) => {
  console.error('fatal:', err)
  process.exit(2)
})
