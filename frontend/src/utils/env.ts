// Runtime configuration. Read from window.__ENV__, populated by:
//   - public/env.js (gitignored, copied from public/env.example.js) for npm run dev
//   - the docker entrypoint's overwrite for production containers
declare global {
  interface Window {
    __ENV__?: Record<string, string | undefined>
  }
}

export function env(key: string, fallback = ''): string {
  if (typeof window !== 'undefined') {
    const v = window.__ENV__?.[key]
    if (v) return v
  }
  return fallback
}
