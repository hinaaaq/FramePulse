# Security & Verification Policy

FramePulse is an Android telemetry and floating HUD utility built to run without `su` (root) access or system partition modifications.

## Supported Versions

Security fixes are shipped on the latest `1.4.x` release line.

| Version | Supported |
| :--- | :---: |
| `1.4.x` | Yes |
| `< 1.4.0` | No |

## Verifying Official APK Releases

1. Download APKs exclusively from the official [GitHub Releases](https://github.com/hinaaaq/FramePulse/releases) page.
2. Compare the downloaded APK hash against the `SHA256SUMS.txt` file attached to that release:
   ```bash
   sha256sum -c SHA256SUMS.txt
   ```
3. Every automated release built by [`.github/workflows/release.yml`](.github/workflows/release.yml) includes a direct **VirusTotal** SHA-256 lookup link in the release notes.

## Application Security Model

| Control | Implementation |
| :--- | :--- |
| **Non-root privilege boundary** | FramePulse never invokes `su` or remounts system partitions. Optional privileged telemetry runs strictly through user-authorized Shizuku (`UID 2000`). |
| **Shell sanitization & watchdogs** | All Shizuku commands pass through [`ShizukuShell`](app/src/main/java/com/shin/framepulse/ShizukuShell.kt), which enforces a package-name allowlist regex (`^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$`), merges output streams to prevent pipe deadlocks, and terminates hung processes via a timeout watchdog. |
| **Reversible session tweaks** | FramePulse never executes `am kill-all`. Temporary session settings (animation scale, refresh rate, `netpolicy` UID whitelist, Wi-Fi scan state, and Private DNS) are saved to `SharedPreferences` before modification and restored on game exit or startup recovery. |
| **Encrypted transport & host allowlist** | `android:usesCleartextTraffic="false"` is enforced in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml). Update checks validate download URLs against an HTTPS host allowlist (`github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`). |
| **Minimal dependency footprint** | The APK depends only on AndroidX, Jetpack Compose, and the open-source Shizuku Binder API library, with zero ad, analytics, or payment SDKs. |
| **Cryptographic leaderboard proof** | [`backend/cloudflare_worker.js`](backend/cloudflare_worker.js) enforces payload size caps, email syntax checks, session bounds (`15s` to `3600s`), 30-second cooldowns, case-insensitive nickname ownership, and constant-time SHA-256 proof comparison. |

## Reporting a Vulnerability

Please **do not** open a public GitHub Issue for security vulnerabilities. Report sensitive findings privately via [GitHub Private Vulnerability Reporting](https://github.com/hinaaaq/FramePulse/security/advisories/new) with reproduction steps and affected versions so we can review and ship a fix responsibly.
