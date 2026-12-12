<p align="center">
  <img src="docs/banner.svg" alt="FramePulse Banner" width="100%" />
</p>

<p align="center">
  <a href="https://github.com/hinaaaq/FramePulse/releases">
    <img src="https://img.shields.io/github/v/release/hinaaaq/FramePulse?include_prereleases&label=Release&color=3B82F6&style=for-the-badge" alt="Latest Release" />
  </a>
  <a href="https://github.com/hinaaaq/FramePulse/releases">
    <img src="https://img.shields.io/github/downloads/hinaaaq/FramePulse/total?label=Downloads&color=38BDF8&style=for-the-badge" alt="Total Downloads" />
  </a>
  <a href="https://github.com/hinaaaq/FramePulse/actions">
    <img src="https://img.shields.io/github/actions/workflow/status/hinaaaq/FramePulse/build.yml?label=CI&style=for-the-badge" alt="CI Build" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9336)-0F172A?style=for-the-badge&logo=android&logoColor=3DDC84" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
</p>

<p align="center">
  <a href="https://github.com/hinaaaq/FramePulse/releases"><strong>Download APK</strong></a>
  &nbsp;·&nbsp;
  <a href="#device-capabilities">Capabilities</a>
  &nbsp;·&nbsp;
  <a href="#installation">Installation</a>
  &nbsp;·&nbsp;
  <a href="SECURITY.md">Security</a>
  &nbsp;·&nbsp;
  <a href="CHANGELOG.md">Changelog</a>
</p>

---

## Overview

**FramePulse** is an Android system telemetry and floating HUD utility built with **Kotlin**, **Jetpack Compose**, and optional **Shizuku (`UID 2000`)** integration — no root required.

It relies strictly on real Android system APIs and reports device capability status transparently rather than using placebo RAM cleaners or `am kill-all`.

### Key Features
- **Real-Time Telemetry & Floating HUD:** FPS, 1% Low (via SurfaceFlinger), CPU/GPU load, battery temperature, power draw (W/mA), RAM, and live TCP ping/jitter. Free-position overlay with separate Portrait/Landscape coordinates.
- **Resizable Home Screen Widget (`1×2` – `4×2`):** Adaptive layouts displaying live FPS, temperature, RAM bar, and a 1-tap HUD toggle.
- **Network Stabilizer & App Launcher:** Wi-Fi Low-Latency Lock, background scan control, Background Data Guard, Quick Private DNS, and per-app launch profiles with automatic state restoration on exit.
- **Customization & Localization:** Clean dark/light themes, custom Home Screen shortcut icon from gallery, and full localization in English, Indonesian, Japanese, Spanish, and Portuguese.
- **Verified Session Benchmarks:** Records 15s+ performance sessions with client/server SHA-256 verification for global leaderboard comparison, plus CSV/PNG export.
- **Open Build Verification:** Every release is built on GitHub Actions with `SHA256SUMS.txt` and a VirusTotal lookup link.

---

## Device Capabilities

| Feature | Tier 1 — Standard | Tier 2 — Shizuku (`UID 2000`) |
| :--- | :---: | :---: |
| Floating HUD Overlay (*Glass, Pill, Deck, Minimal*) | ✓ | ✓ |
| Resizable Home Screen Widget (`1×2` – `4×2`) & Quick Settings Tile | ✓ | ✓ |
| Choreographer Frame Pacing, Thermal, Power, RAM & Network I/O | ✓ | ✓ |
| **SurfaceFlinger** Native Frame Timing & 1% Low | — | ✓ |
| **Android Game Mode** & Per-App Profiles | — | ✓ |
| **Power HAL** Fixed Performance + Auto-Thermal Guard | — | ✓ |
| **ART Compiler** (`speed-profile` / `speed` per package) | — | ✓ |

---

## Architecture

```mermaid
flowchart LR
    A[FramePulse App<br/>Kotlin + Compose] -->|Tier 1 Standard| B[Android APIs<br/>Choreographer · Battery · RAM]
    A -->|Tier 2 Shizuku UID 2000| C[System Services<br/>SurfaceFlinger · GameManager · PowerHAL]
    A -->|Overlay & Widget| D[Floating HUD & Home Widget]
    A -->|HTTPS / SHA-256 Proof| E[Cloudflare Workers<br/>Verified Leaderboard]
```

---

## Installation

1. Download the latest APK from [**GitHub Releases**](https://github.com/hinaaaq/FramePulse/releases).
2. Install the APK and grant **Display over other apps** in the **Setup** tab.
3. *(Optional)* Start [**Shizuku**](https://shizuku.rikka.app/) and authorize FramePulse in **Setup** to enable Tier 2 telemetry (`SurfaceFlinger`, Game Mode, and Power HAL).

All official builds are signed with a persistent release keystore, so updates install directly over previous versions without losing settings or benchmark history.

---

## Support & License

FramePulse is free and open source without ads or paywalls. Optional support: [Tako](https://tako.id/Lazyperson).

Copyright © 2026 **Shin ([@hinaaaq](https://github.com/hinaaaq))**. See [LICENSE](LICENSE) and [SECURITY.md](SECURITY.md).
