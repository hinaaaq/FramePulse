# Changelog

All notable changes to FramePulse are documented in this file. Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions adhere to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.4.1](https://github.com/hinaaaq/FramePulse/compare/v1.4.0...v1.4.1) - 2026-12-28

### Added
- Documented the visual design system, palette roles, type scale, and accessibility invariants in [`DESIGN.md`](DESIGN.md).
- Added explicit loading labels, network error recovery with Retry, and actionable empty states to the global leaderboard dialog.
- Exposed live device capability indicators directly on Monitor Overview without navigating to Setup.

### Changed
- Recalibrated `TextSecondary` (`#B0BEC5`), `TextMuted` (`#94A3B8`), semantic threshold colors, and theme accents so every text pairing reaches at least `4.5:1` WCAG AA contrast across all 9 themes and the Frosted Light widget.
- Switched button label contrast selection to WCAG 2.x relative luminance (`contrastOn`) instead of static dark or light foregrounds.
- Reduced visual noise to one theme accent per screen, reserving status colors strictly for live FPS, thermal, charging, and ping thresholds.
- Cleaned UI copy across all 5 languages to remove em dashes, decorative arrows, decorative checkmarks, stacked exclamation marks, and all-caps emphasis.

### Fixed
- Raised every interactive button, chip, tab, and link to a minimum `44dp` touch target height.
- Added TalkBack `Role` and `selected` semantics on tabs, chips, and theme cards, visible keyboard/D-Pad focus indication, `contentDescription` labels on icon actions, and support for Android's `Remove animations` setting.
- Replaced low-contrast white text over amber gradients on `DEV` and `OWNER` badges.

## [1.4.0](https://github.com/hinaaaq/FramePulse/compare/v1.3.1...v1.4.0) - 2026-12-12

### Added
- Resizable Home Screen widget (`1x1` to `4x2`) with 5 responsive layouts (`mini`, `tall`, `bar`, `medium`, `full`) and 3 selectable surface styles (Liquid Glass, Slate Dark, Frosted Light).
- Custom Home Screen shortcut icon generator with EXIF orientation correction, interactive pan/pinch/zoom `512x512` cropping, and live header synchronization.
- Segmented sub-tab navigation across Monitor, Apps & Games, and Setup to reduce vertical scroll depth.
- Beta pre-release workflow (`beta.yml`), Slate Clean repository header graphic, and GitHub Issue and Pull Request templates.

### Changed
- Adopted the Slate Clean default surface palette (`#0C0F14` / `#141820` / `#3B82F6`) with matched two-column card heights (`IntrinsicSize.Min`).
- Completed end-to-end UI localization across English, Indonesian, Japanese, Spanish, and Portuguese.

### Fixed
- Fixed Samsung One UI widget pin previews and text clipping by replacing theme-dependent progress bar styles, adding `previewLayout`, calibrating cell breakpoints, and disabling `includeFontPadding`.
- Eliminated HUD toggle race conditions between the Home Screen widget, `OverlayService`, and Quick Settings tile via optimistic state broadcasts.
- Removed legacy launcher `<activity-alias>` entries that caused icon cache staleness on One UI.
- Preserved active tab and sub-tab state across screen rotations (`rememberSaveable`) and added Android 8-9 MediaStore fallback for PNG benchmark card exports.

## [1.3.1](https://github.com/hinaaaq/FramePulse/compare/v1.3.0...v1.3.1) - 2026-12-04

### Changed
- Moved recurring Compose animations (`infiniteTransition`, `animateFloatAsState`, `SmoothMetricBar`) to the GPU draw phase (`graphicsLayer` and `Canvas`) to eliminate per-frame layout recompositions on 90Hz+ displays.
- Unified theme tokens (`LocalAppTheme`) and edge-to-edge cutout/gesture-bar insets across onboarding, dialogs, and `CrashActivity`.
- Added `@Immutable` UI model annotations, `48dp` switch rows with `Role.Switch`, and layout-stable game list loading states.

### Fixed
- Removed sub-1.0 `--downscale` overrides in `GameLauncher` and `GameProfileEngine` that cropped game viewports on Android 14-16 and One UI, and added startup auto-healing (`healLegacyDownscaleOverrides`) to clear sticky `game_overlay` flags.
- Separated single-tap and double-tap HUD gestures with a `260ms` debounce so collapsing to Mini mode no longer toggles the quick action bar.
- Extended foreground session grace timers during in-game OAuth logins (WeChat, QQ, browser) while restoring tweaks within ~6 seconds after returning to the Home launcher.
- Prevented game session exit from turning off a manually enabled Network Stabilizer toggle.

## [1.3.0](https://github.com/hinaaaq/FramePulse/compare/v1.2.4...v1.3.0) - 2026-12-02

### Added
- Network Stabilizer (`NetworkStabilizer.kt`) featuring Wi-Fi low-latency lock, background Wi-Fi scan pause, `netpolicy` background data guard with app UID whitelisting, Private DNS presets, and crash-safe state rollback.
- Demand-driven TCP handshake probe (`1.1.1.1:443` with `8.8.8.8:443` fallback) measuring live ping and jitter (`ms`) in the HUD and Monitor tab.
- Built-in Game Launcher with automatic `CATEGORY_GAME` discovery, manual app picker, per-app performance profiles, and automatic settings restoration on exit.
- Free-position floating HUD storing independent fractional coordinates for Portrait and Landscape orientations with optional edge snapping.

### Changed
- Removed all remaining license and payment endpoints from the Cloudflare Worker (`backend/cloudflare_worker.js`), adding payload bounds, email validation, 30-second rate limiting, and case-insensitive nickname ownership checks.

## [1.2.4](https://github.com/hinaaaq/FramePulse/compare/v1.2.3...v1.2.4) - 2026-12-01

### Changed
- Unlocked all themes, HUD accent palettes, Shizuku telemetry sensors, performance tweaks, and CSV/PNG benchmark exports for every user without paywalls, subscriptions, or license keys.

## [1.2.3](https://github.com/hinaaaq/FramePulse/compare/v1.2.0...v1.2.3) - 2026-11-25

### Added
- Rolling 1% Low FPS calculation directly from `SurfaceFlinger` frame timestamps and hardware thermal throttling status via `PowerManager` (Android 10-16).
- Game-only Auto-Show HUD detection (`CATEGORY_GAME` + active `SurfaceView`) that hides the overlay automatically on the Home launcher.
- Bilingual English and Indonesian UI localization and benchmark session delta comparisons.

### Security
- Introduced `ShizukuShell` with strict package-name regex validation, `pingBinder` and permission checks, merged output streams to prevent pipe deadlocks, and process timeout watchdogs.
- Enforced `android:usesCleartextTraffic="false"`, backup exclusion rules for sensitive files, multi-process crash-loop protection on `:crash`, and removal of `am kill-all` from Quick Boost.

## [1.2.0](https://github.com/hinaaaq/FramePulse/compare/v1.1.0...v1.2.0) - 2026-11-24

### Added
- Non-root Shizuku tweaks: standby bucket restriction for heavy background apps, refresh-rate lock (`Auto`, `60Hz`, `90Hz`), reduced window animation scale (`0.5x`), per-game ART `speed` compilation, and one-tap tweak reset.
- HUD thermal alert above `42.0°C`, double-tap Mini mode toggle with haptic feedback, and game-aware overlay visibility.
- Benchmark frametime (`ms`), stutter count, stability percentage, CSV export to `Download/FramePulse/`, and `1080x640` PNG summary card export.
- First-launch language selector, post-update What's New dialog, and GitHub Releases update checker with version skip support.

## [1.1.0](https://github.com/hinaaaq/FramePulse/compare/v1.0.1...v1.1.0) - 2026-11-24

### Added
- Local benchmark history (`BenchmarkHistoryStore`) storing up to 20 recorded runs with `Avg FPS`, `1% Low`, and `Peak Temp` deltas against previous sessions.
- `COMPACT` and `DETAILED` HUD density presets (`HudPresetManager`) with per-game profile persistence.

## [1.0.1](https://github.com/hinaaaq/FramePulse/compare/v1.0.0...v1.0.1) - 2026-11-23

### Added
- In-app GitHub Releases update checker, unrestricted benchmark session recording, and quick `REC` trigger directly on the floating HUD.

## [1.0.0](https://github.com/hinaaaq/FramePulse/releases/tag/v1.0.0) - 2026-11-23

### Added
- Initial stable release with Tier 1 (Standard Android APIs) and Tier 2 (`Shizuku UID 2000`) capability detection.
- Real-time FPS, frametime, CPU/GPU load, RAM, battery temperature, power draw (`W`), and network throughput telemetry.
- Customizable floating HUD overlay with cubic Bezier sparkline, touch-through lock, Android Game Mode integration, and thermally guarded Power HAL fixed performance mode.
