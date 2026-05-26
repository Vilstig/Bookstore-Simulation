// Runtime config consumed by src/utils/env.ts at app load. In Docker this file
// is overwritten by the container entrypoint with values from the environment.
// For local dev: copy this file to env.js (gitignored) and adjust as needed.
window.__ENV__ = {
  API_URL: "http://localhost:8080",
  // Paste your Google OAuth 2.0 Web application Client ID here
  // (Cloud Console -> APIs & Services -> Credentials).
  GOOGLE_OAUTH_CLIENT_ID: "",
  LOCATION: "Politechnika Wrocławska, Wrocław, Polska",
  LOCATION_NAME: "Politechnika Wrocławska"
};
