# FramePulse Leaderboard Worker (`backend/`)

Zero-dependency Cloudflare Worker backing the verified benchmark leaderboard in FramePulse.

## Endpoints

| Method | Path | Description |
| :--- | :--- | :--- |
| `GET` | `/api/leaderboard/top` | Returns up to 30 sanitized top benchmark entries (`Cache-Control: public, max-age=15`) merged across sharded KV records. Internal `ownerTag` and `hasClientKey` fields are stripped before responding. |
| `POST` | `/api/leaderboard/submit` | Validates a recorded benchmark run (`15s` to `3600s`), checks constant-time `v2` SHA-256 session proof with per-install 256-bit `clientKey` and 5-minute timestamp window, enforces 30-second per-account and per-IP cooldowns, serializes writes against KV races, and prevents case-insensitive nickname hijacking. |
| `GET` | `/` | Health check returning service metadata. |

## Storage & Secrets

- **KV Binding:** `LICENSES` stores individual sharded entries (`lb:entry:<game>:<nick>`), short-lived rate-limit keys (`lb:rl:*`), and the merged top-50 snapshot (`leaderboard:global`).
- **Optional Secret:** `OWNER_API_SECRET` gates the `isOwner` developer badge via constant-time verification of the `X-FramePulse-Owner-Key` header (never granted from client-supplied email alone).

## Local Testing & Deployment

Run the offline Node.js verification suite (requires Node.js 20+, zero `npm install` packages needed):

```bash
node backend/test_worker.mjs
```

Production deployments run automatically via [`.github/workflows/deploy-worker.yml`](../.github/workflows/deploy-worker.yml) when `backend/cloudflare_worker.js` changes on `main` (requiring `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID` repository secrets).
