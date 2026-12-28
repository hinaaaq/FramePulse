<p align="center">
  <img src="docs/banner.svg" alt="FramePulse: Android System Telemetry and Floating HUD" width="1200" height="300" />
</p>

<p align="center">
  <a href="https://github.com/hinaaaq/FramePulse/releases">
    <img src="https://img.shields.io/github/v/release/hinaaaq/FramePulse?label=Release&color=3B82F6&style=flat-square" alt="Latest Release" />
  </a>
  <a href="https://github.com/hinaaaq/FramePulse/releases">
    <img src="https://img.shields.io/github/downloads/hinaaaq/FramePulse/total?label=Downloads&color=60A5FA&style=flat-square" alt="Total Downloads" />
  </a>
  <a href="https://github.com/hinaaaq/FramePulse/actions/workflows/build.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/hinaaaq/FramePulse/build.yml?label=CI&style=flat-square" alt="CI Status" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--36)-141820?style=flat-square&logo=android&logoColor=34D399" alt="Android 8.0+ (API 26-36)" />
  <img src="https://img.shields.io/badge/Kotlin-1.9.24%20%C2%B7%20Compose-141820?style=flat-square&logo=kotlin&logoColor=60A5FA" alt="Kotlin 1.9.24 and Jetpack Compose" />
</p>

<p align="center">
  <a href="https://github.com/hinaaaq/FramePulse/releases/latest"><strong>Download Latest APK</strong></a>
  &nbsp;&middot;&nbsp;
  <a href="#capability-tiers">Capability Tiers</a>
  &nbsp;&middot;&nbsp;
  <a href="#installation">Installation</a>
  &nbsp;&middot;&nbsp;
  <a href="#building-from-source">Build from Source</a>
  &nbsp;&middot;&nbsp;
  <a href="DESIGN.md">Design System</a>
  &nbsp;&middot;&nbsp;
  <a href="SECURITY.md">Security</a>
  &nbsp;&middot;&nbsp;
  <a href="CHANGELOG.md">Changelog</a>
</p>

---

## About FramePulse

FramePulse is an Android system telemetry monitor and floating HUD built with Kotlin, Jetpack Compose, and optional [Shizuku](https://shizuku.rikka.app/) (`UID 2000`) integration. It operates without root access.

Every metric and system control uses documented Android platform interfaces or sanitized `UID 2000` shell calls. FramePulse never runs `am kill-all` or placebo RAM cleaners, records original system settings in `SharedPreferences` before applying session tweaks, and restores them automatically when a game exits.

### Core Capabilities

| Area | What It Includes |
| :--- | :--- |
| **Floating HUD & Live Telemetry** | FPS, rolling 1% Low (`SurfaceFlinger`), frametime (`ms`), CPU per-core load and clocks, GPU load, RAM usage, battery temperature, power draw (`W` / `mA`), network throughput, and TCP ping/jitter (`1.1.1.1:443` with `8.8.8.8:443` fallback). Supports separate Portrait and Landscape screen coordinates, touch-through lock, and double-tap collapse. |
| **Home Widget & Quick Tile** | Resizable Home Screen widget (`1x1` to `4x2`, 5 responsive layouts) in Liquid Glass, Slate Dark, and Frosted Light styles, paired with an Android Quick Settings tile for one-tap HUD control. |
| **App Profiles & Network Stabilizer** | Per-game launch profiles (Android Game Mode, refresh-rate lock, `0.5x` animation scale, native resolution protection), Wi-Fi low-latency lock, background Wi-Fi scan pause, `netpolicy` background data guard with app UID whitelisting, and Private DNS presets (System, Cloudflare, Google). |
| **Session Benchmarks & Export** | Records 15-second to 60-minute gameplay sessions with local history deltas (`Avg FPS`, `1% Low`, `Peak Temp`), CSV export to `Download/FramePulse/`, `1080x640` PNG summary cards, and optional SHA-256 verified submissions to the global leaderboard. |
| **Themes, Custom Icon & Languages** | Slate Clean default palette plus switchable themes passing WCAG AA (`4.5:1`) contrast, interactive `512x512` gallery shortcut cropper, and localization in English, Indonesian, Japanese, Spanish, and Portuguese. |

---

## Capability Tiers

FramePulse runs immediately after granting overlay permission (Tier 1) and unlocks deeper system telemetry when paired with Shizuku (Tier 2).

| Feature | Tier 1: Standard | Tier 2: Shizuku (`UID 2000`) |
| :--- | :---: | :---: |
| Floating HUD overlay (*Glass, Pill, Deck, Minimal*) | Yes | Yes |
| Resizable Home Screen widget (`1x1` to `4x2`) & Quick Settings tile | Yes | Yes |
| Choreographer frame pacing, battery temperature, power draw, RAM & TCP ping | Yes | Yes |
| Wi-Fi low-latency lock (`WIFI_MODE_FULL_LOW_LATENCY`) | Yes | Yes |
| Session benchmark recorder with CSV and PNG export | Yes | Yes |
| `SurfaceFlinger` native layer frame timing & rolling 1% Low FPS | No | Yes |
| Android `GameManagerService` modes & per-app refresh-rate profiles | No | Yes |
| Power HAL fixed performance mode with thermal auto-cooldown (`>= 42C`) | No | Yes |
| Background data guard (`netpolicy`), Wi-Fi scan control & Private DNS switch | No | Yes |
| Per-package ART compilation (`speed-profile` / `speed`) & cache trim | No | Yes |

---

## Architecture & Repository Layout

```mermaid
flowchart LR
    A["FramePulse App (Kotlin + Compose)"] -->|"Tier 1: Standard APIs"| B["Choreographer, BatteryManager, ActivityManager, WifiLock"]
    A -->|"Tier 2: Shizuku UID 2000"| C["SurfaceFlinger, GameManager, Power HAL, NetPolicy"]
    A -->|"WindowManager & AppWidget"| D["Floating HUD, Quick Tile & 5-Tier Widget"]
    A -->|"HTTPS + SHA-256 Proof"| E["Cloudflare Worker Leaderboard API"]
```

```text
FramePulse/
├── app/
│   ├── src/main/java/com/shin/framepulse/   # Compose UI, OverlayService, ShizukuShell, telemetry engines
│   ├── src/main/res/                        # Adaptive Slate icons, 5-tier widget layouts, XML backup rules
│   ├── src/test/java/com/shin/framepulse/   # Android JVM unit tests (JUnit 4)
│   └── proguard-rules.pro                   # Keep rules for Shizuku Binder and Android entry points
├── backend/
│   ├── cloudflare_worker.js                 # Cloudflare Worker + KV verified leaderboard API
│   ├── test_worker.mjs                      # Zero-dependency Node.js test suite for Worker endpoints
│   └── README.md                            # API specification and Wrangler deployment notes
├── docs/banner.svg                          # Slate Clean repository header graphic
├── .github/workflows/                       # CI build/lint/test, signed release, beta, and Worker deploy
├── DESIGN.md                                # Design system, WCAG AA contrast tokens, and UI decisions
├── CONTRIBUTING.md                          # Local build instructions and contribution guidelines
├── SECURITY.md                              # APK SHA-256 verification and vulnerability reporting policy
└── CHANGELOG.md                             # Version history
```

---

## Installation

1. Download the signed APK (`FramePulse-vX.Y.Z-signed.apk`) and `SHA256SUMS.txt` from [GitHub Releases](https://github.com/hinaaaq/FramePulse/releases/latest).
2. *(Recommended)* Verify the file checksum before installing:
   ```bash
   sha256sum -c SHA256SUMS.txt
   ```
3. Install the APK on Android 8.0 or newer (`API 26+`), open the **Setup** tab, and grant **Display over other apps**.
4. *(Optional)* Install and start [Shizuku](https://shizuku.rikka.app/) via Wireless Debugging, then tap **Authorize Shizuku** in FramePulse to enable Tier 2 features.

Official releases are signed with a persistent release keystore, allowing direct upgrades over earlier installations without clearing preferences or local benchmark history.

---

## Building from Source

### Prerequisites
- JDK 17 (Temurin recommended)
- Android SDK Platform 35 (`ANDROID_HOME` configured)
- Node.js 20+ (for Cloudflare Worker API tests)

### Verify & Build

Run the backend test suite, Android JVM unit tests, Android Lint, and debug APK build from the repository root:

```bash
# Run Cloudflare Worker leaderboard tests
node backend/test_worker.mjs

# Run Android unit tests, Lint analysis, and assemble debug APK
./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon
```

The generated debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. For contributor conventions and architecture rules, read [CONTRIBUTING.md](CONTRIBUTING.md) and [DESIGN.md](DESIGN.md).

---

## Support & License

FramePulse is free to download and use, with zero ads, tracking SDKs, or paywalls. Voluntary developer support is available via [Tako](https://tako.id/Lazyperson).

Copyright &copy; 2026 **Shin ([@hinaaaq](https://github.com/hinaaaq))**. Source code is published for transparency, security auditing, and personal non-commercial builds under the terms in [LICENSE](LICENSE). For vulnerability disclosure, see [SECURITY.md](SECURITY.md).
