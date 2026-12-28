# Contributing to FramePulse

Thank you for taking the time to audit, test, or improve FramePulse. Before opening an issue or pull request, review the guidelines below and check the [License](LICENSE).

## Local Development Setup

### Requirements
- **JDK 17** (Eclipse Temurin 17 matches CI)
- **Android SDK** with Platform 35 (`compileSdk = 35`, `minSdk = 26`)
- **Node.js 20+** (runs the zero-dependency Cloudflare Worker test suite)

### Running Checks Locally

Every pull request runs [`build.yml`](.github/workflows/build.yml). Execute the same checks locally before pushing:

```bash
# 1. Verify Cloudflare Worker leaderboard API
node backend/test_worker.mjs

# 2. Run Android JVM unit tests, Android Lint, and debug APK compilation
./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon
```

## Engineering & Design Rules

### System Safety
- Route all Shizuku `UID 2000` commands through [`ShizukuShell`](app/src/main/java/com/shin/framepulse/ShizukuShell.kt) and sanitize package names via `ShizukuShell.sanitizePackage()`.
- Never execute `am kill-all` or force-stop system services.
- Keep `--downscale disable` on game profiles so One UI and Android 14-16 viewports render at native bounds without edge cropping.
- Save original device settings in [`Prefs`](app/src/main/java/com/shin/framepulse/Prefs.kt) before applying temporary session tweaks so interrupted sessions roll back cleanly on startup.

### Design System & Accessibility ([`DESIGN.md`](DESIGN.md))
- Keep normal text at or above the `4.5:1` WCAG AA contrast ratio across every shipped theme and widget style.
- Maintain a `44.dp` minimum touch target height (`48.dp` on switch rows), preserve keyboard and D-Pad focus indication, expose explicit `Role` and `contentDescription` semantics, and respect Android's reduced-motion setting (`ANIMATOR_DURATION_SCALE == 0f`).
- Avoid decorative background grids, endless idle pulse loops, decorative emoji in UI copy, and em dashes.

### Localization & Code Hygiene
- Add or update user-facing strings in [`AppStrings.kt`](app/src/main/java/com/shin/framepulse/AppStrings.kt) across all five supported languages (English, Indonesian, Japanese, Spanish, and Portuguese).
- Follow [`.editorconfig`](.editorconfig) (`UTF-8`, `LF`, 4-space indentation for Kotlin/XML, 2-space indentation for JS/JSON/YAML/Markdown).
- Write short comments only when documenting non-obvious constraints, platform workarounds, or concurrency invariants.

## Submitting Pull Requests

- Target the `main` branch from a descriptive topic branch (`fix/widget-sync`, `feat/sensor-export`, `docs/setup-guide`).
- Keep pull requests focused on a single concern and include verification steps in the PR description.
- Add or update unit tests in `app/src/test/` or `backend/test_worker.mjs` when modifying parsing, validation, or scoring logic.
