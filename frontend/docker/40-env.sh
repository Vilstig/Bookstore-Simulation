#!/bin/sh
set -eu

# Overwrite env.js with the runtime container env. Values come from .env.app
# loaded by tiny-deployer's compose env_file:. Single-quoted heredoc so only
# envsubst expands ${VAR} - no accidental command substitution from values.
envsubst > /usr/share/nginx/html/env.js <<'EOF'
window.__ENV__ = {
  API_URL: "${API_URL}",
  GOOGLE_OAUTH_CLIENT_ID: "${GOOGLE_OAUTH_CLIENT_ID}",
  LOCATION: "${LOCATION}",
  LOCATION_NAME: "${LOCATION_NAME}"
};
EOF
