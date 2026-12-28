# FramePulse Leaderboard Worker (`backend/`)

Zero-dependency Cloudflare Worker backing the verified benchmark leaderboard in FramePulse.

## Endpoints

| Method | Path | Description |
| :--- | :--- | :--- |
| `GET` | `/api/leaderboard/top` | Returns up to 30 sanitized top benchmark entries (`Cache-Control: public, max-age=15`). Internal `ownerTag` hashes are stripped before responding. |
| `POST` | `/api/leaderboard/submit` | Validates a recorded benchmark run (`15s` to `3600s`), checks constant-time SHA-256 session proof, enforces a 30-second per-account/per-game cooldown, prevents case-insensitive nickname hijacking, and stores the top 50 scores in Cloudflare KV. |
| `GET` | `/` | Health check returning service metadata. |

## Storage Binding

Configure one Cloudflare KV namespace binding named `LICENSES` on the `framepulse-api` Worker. It stores the leaderboard JSON array under key `leaderboard:global`.

## Local Testing & Deployment

Run the offline Node.js verification suite (requires Node.js 20+, zero `npm install` packages needed):

```bash
node backend/test_worker.mjs
```

Production deployments run automatically via [`.github/workflows/deploy-worker.yml`](../.github/workflows/deploy-worker.yml) when `backend/cloudflare_worker.js` changes on `main` (requiring `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID` repository secrets).
