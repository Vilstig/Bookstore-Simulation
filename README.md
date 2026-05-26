# Księgarnia

> **Portfolio Note:** This repository is a sanitized, public clone of a private, collaborative project, hosted here with permission for portfolio and CV purposes.
> 
> **My Key Contributions to this Project:**
> * Designed the Spring Boot backend REST API and managed database migrations


Spring Boot backend + Vue 3 frontend. Google SSO with role-based access control (BASIC / EMPLOYEE / ADMIN).

## Run locally

### Prerequisites

- Java 17 (for the backend)
- Node.js 20+ (for the frontend)
- A Google Cloud OAuth 2.0 **Web application** Client ID with `http://localhost:3000` listed under *Authorized JavaScript origins*

### Backend (IntelliJ)

1. Open the `backend/` folder in IntelliJ.
2. Create the secrets file `backend/src/main/resources/application-local.properties` (gitignored). Example:
   ```properties
   google.oauth.client-id=YOUR_CLIENT_ID.apps.googleusercontent.com
   app.jwt.secret=any-32+-byte-random-string
   app.admin.default-email=you@example.com
   ```
   The email here is auto-promoted to `ADMIN` on every login. Built-in defaults you can override if needed:
   - `app.jwt.expiration-minutes` — access token lifetime (default `15`).
   - `app.jwt.refresh-expiration-minutes` — refresh token lifetime (default `20160`, i.e. 14 days).
   - `app.cors.allowed-origins` — comma-separated browser origins (default `http://localhost:3000`).
3. Open **Run → Edit Configurations…** → Spring Boot config for `BooksApplication` → set **Active profiles** to `local`.
4. Run. Backend starts at <http://localhost:8080>.

### Frontend (npm)

1. Create `frontend/public/env.js` by copying `public/env.example.js` (`env.js` is gitignored). Paste your Google OAuth Web Client ID into `GOOGLE_OAUTH_CLIENT_ID` — use the **same Client ID** as the backend (Cloud Console → APIs & Services → Credentials). The default `API_URL` already points at `http://localhost:8080`; adjust `LOCATION` / `LOCATION_NAME` if you want a different map.
2. Install and run:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
3. Open <http://localhost:3000> and click **Sign in with Google**.

### Deployment

Both frontend and backend read configuration from environment variables.

Frontend config is injected at runtime: the container entrypoint regenerates `/env.js` (read by `src/utils/env.ts` into `window.__ENV__`) from the container's environment, so the same image works in any environment. The frontend image takes `API_URL`, `GOOGLE_OAUTH_CLIENT_ID`, `LOCATION`, `LOCATION_NAME`. Backend variables follow Spring Boot's relaxed binding: each property maps to an uppercase, underscore-separated env var. The shared `GOOGLE_OAUTH_CLIENT_ID` is the same name on both sides — one env-var line covers both services. Excerpt from `application.properties`:

```properties
google.oauth.client-id=${GOOGLE_OAUTH_CLIENT_ID:}
app.jwt.secret=${APP_JWT_SECRET:}
app.jwt.expiration-minutes=${APP_JWT_EXPIRATION_MINUTES:15}
app.jwt.refresh-expiration-minutes=${APP_JWT_REFRESH_EXPIRATION_MINUTES:20160}
app.admin.default-email=${APP_ADMIN_DEFAULT_EMAIL:}
app.cors.allowed-origins=${APP_CORS_ALLOWED_ORIGINS:http://localhost:3000}
```

#### tiny-deployer

The repo ships templates for [tiny-deployer](https://github.com/BBrejna/tiny-deployer) at the root:

- [`tiny-deployer-compose.yml`](tiny-deployer-compose.yml) — multi-service compose. `web` (frontend) reverse-proxies `/api/*` to the internal `api` (backend) over the compose network, so the browser only ever talks to one origin.
- [`.github/workflows/tiny-deployer.yml`](.github/workflows/tiny-deployer.yml) — builds both images, pushes to GHCR (under `ghcr.io/<owner>/<repo>/{web,api}:<sha>`), POSTs the signed deploy webhook.

Register the project on the deploy server with `--service web --port 80`, set the env vars listed in the compose file's header comment via `tiny-deployerctl env set`, and pushes to `main` will deploy automatically.
