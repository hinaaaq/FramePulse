# Changelog

## [1.4.1] - 2026-12-28

### Added
- **Written design direction (`DESIGN.md`):** Product identity, palette roles, type scale, spacing and motion rules that every screen now follows.
- **Leaderboard recovery states:** Labeled loading state, error state with a Retry button, and an actionable empty state.
- **Capability status on Monitor Overview:** Shows which features work on this device without opening Setup.

### Changed
- **WCAG AA contrast across all 9 themes:** Recalibrated `TextSecondary` (`#B0BEC5`), `TextMuted` (`#94A3B8`), status colors and theme accents so every text pair reaches at least 4.5:1, including the Frosted Light widget.
- **Readable text on accent buttons:** Button labels pick dark or light text from the background luminance instead of fixed black or white.
- **Calmer layout:** One accent per screen, status colors only for live thresholds (FPS, temperature, ping), flatter section headers, fewer nested boxes, and a lighter Quick Settings tile note.
- **Copy cleanup in 5 languages:** Removed em dashes, decorative arrows and checkmarks, stacked exclamation marks and shouting caps.

### Fixed
- **Touch targets:** Every button, chip, tab and link is at least 44dp tall (several were 24 to 40dp).
- **Accessibility:** TalkBack roles and selected state on tabs, chips and theme cards; visible focus ripple for keyboard and D-pad; animations respect the system "Remove animations" setting; search field has a visible label; clear and remove buttons have content descriptions.
- **Badge contrast:** DEV and OWNER badges no longer place white text on an amber gradient.
- **Code comments:** Removed banner, changelog and narration comments without touching executable code.

## [1.4.0] - 2026-12-12

### Added
- **Resizable Home Screen Widget (`1×1` to `4×2`) & 3 Live Styles:** Adaptive 5-tier widget layouts (`mini`, `tall`, `bar`, `medium`, `full`) responding to `onAppWidgetOptionsChanged`, with selectable **Liquid Glass**, **Slate Dark**, and **Frosted Light** styles, ripple feedback, live status indicator, RAM progress bar, and 1-tap HUD toggle.
- **Custom Gallery App Icon with Interactive Cropper:** Choose any photo from gallery with automatic EXIF orientation correction, frame with pan/pinch/zoom slider (`512×512` OOM-safe PNG), customize the label, and pin an adaptive Home Screen shortcut while updating the in-app header logo.
- **Sub-Tab Navigation:** Organized Monitor, Apps/Games, and Setup into focused segmented sub-tabs with smooth color transitions to reduce scroll density.
- **Dedicated Beta CI Pipeline & Repo Templates:** Added `beta.yml` pre-release workflow, redesigned Slate Clean `docs/banner.svg`, and added GitHub Issue & PR templates.

### Changed
- **Slate Clean Default UI:** Overhauled default palette (`#0C0F14` / `#141820` / `#3B82F6`), balanced two-column card heights (`IntrinsicSize.Min`), harmonized header/support accents, and refined vector iconography for general-purpose clarity.
- **Full 5-Language Localization:** Completed end-to-end localization across English, Indonesian, Japanese, Spanish, and Portuguese (including Setup badges, What's New dialog, widgets, and custom icon tools).

### Fixed
- **One UI Widget Pin Preview & Text Overlap:** Replaced theme-dependent `?android:attr/progressBarStyleHorizontal` with `@android:style/Widget.ProgressBar.Horizontal`, added `previewLayout` + `EXTRA_APPWIDGET_PREVIEW`, introduced `widget_framepulse_mini`, calibrated breakpoints, and enabled `includeFontPadding="false"`.
- **Widget & Overlay State Synchronization:** Fixed HUD toggle race condition via optimistic state + `applicationContext` sticky broadcast, synced widgets on `OverlayService` start/destroy and Quick Settings tile clicks, and added throttled 15s updates while active.
- **Launcher Icon Alias Cache Cleanup:** Removed legacy `<activity-alias>` entries that prevented launcher icon refreshes on One UI and restored the clean adaptive Slate icon directly on `MainActivity`.
- **Rotation State & Core Hardening:** Preserved active tab/sub-tab selection across screen rotations (`rememberSaveable`), hardened `ShizukuShell`, `PingProbe`, `NetworkStabilizer` restore paths, Android 8–9 PNG export fallback, SemVer beta-to-stable update checks, and Cloudflare Worker leaderboard validation/rate limiting.

## [1.3.1] - 2026-12-04

### Fixed
- **Fix Layar Game Ke-Crop / Zoom-In (Android 14–16 / One UI):** Menghapus paksaan `--downscale < 1.0` (`0.85`/`0.80`/`0.75`) pada [`GameLauncher`](app/src/main/java/com/shin/framepulse/GameLauncher.kt) dan [`GameProfileEngine`](app/src/main/java/com/shin/framepulse/GameProfileEngine.kt) yang menyebabkan game seperti Valorant Mobile terpotong di tepi layar.
- **Auto-Heal Otomatis Saat Startup (`ShizukuPerformanceTweaks.healLegacyDownscaleOverrides`):** Membersihkan sisa `device_config game_overlay` & mereset `--downscale disable` secara otomatis begitu Shizuku aktif, bahkan jika game dibuka langsung dari *Home Screen* tanpa lewat tab Games.
- **Fix Double-Tap HUD Membuka Bar Tombol Secara Tidak Sengaja (`OverlayService`):** Memisahkan gesture *single-tap* vs *double-tap* dengan debounce 260 ms sehingga *double-tap* ke Mode Mini selalu bersih tanpa memunculkan baris `BST REC MODE LOCK X`.
- **Proteksi Sesi Saat Login In-Game (WeChat / QQ / Browser OAuth) & Buka FramePulse:** Sesi game aktif kini tidak lagi terputus prematur saat *popup* login OAuth muncul hingga ~30 detik atau saat pengguna membuka FramePulse untuk mengatur HUD, namun tetap otomatis pulih dalam ~6 detik saat keluar ke *Home Screen*.
- **Isolasi Manual Network Stabilizer:** Mematikan HUD atau mengakhiri sesi game kini tidak lagi mematikan *Network Stabilizer* yang dinyalakan manual oleh pengguna di tab Games.
- **Perbaikan Teks Preset (`Scale disablex` → `Resolusi Native`) & Validasi Paket Game:** Memperbaiki format status preset di [`GameBooster`](app/src/main/java/com/shin/framepulse/GameBooster.kt), memperbarui deskripsi [`GamePresetDialog`](app/src/main/java/com/shin/framepulse/GamePresetDialog.kt), menyinkronkan preview HUD 1:1 (Ping & 1% Low), menambahkan game manual ke deteksi *Auto-Show HUD*, serta membersihkan seluruh *Android Lint error* dan *Kotlin compiler warnings*.

### Changed (UI/UX & 90Hz Compose Performance Audit)
- **Zero-Recomposition 90Hz Animations (`UiComponents`, `WelcomeScreen`):** Memindahkan pembacaan animasi `infiniteTransition` & `animateFloatAsState` ke fase *Draw/GPU* (`Modifier.graphicsLayer` & `Canvas` `SmoothMetricBar`) serta `updateTransition` terpadu di `PillChip`, memangkas beban rekomposisi & *layout pass* dari puluhan kali/detik menjadi **0/detik** di perangkat mid-range.
- **Unifikasi Penuh 7 Tema (`LocalAppTheme`) & Edge-to-Edge Safe Areas:** Seluruh dialog (`ThemePickerDialog`, `GamePresetDialog`, `LeaderboardDialog`, `AboutAppDialog`, `WhatsNewUpdateDialog`, `ProSupporterDialog`), `FirstLaunchLanguageScreen`, `WelcomeOnboardingScreen`, dan `CrashActivity` kini 100% mengikuti token tema aktif dan aman dari *camera cutout* / *gesture bar*.
- **Stateful Preset Chips, 48dp Accessible Rows & `@Immutable` Stability:** Chip posisi layar HUD & preset sensor kini menampilkan status aktif secara *real-time*, seluruh baris switch memakai `heightIn(min = 48.dp)` + `Role.Switch`, daftar game memiliki *loading state* bebas loncatan layout + tombol hapus 36dp, serta seluruh model UI ditandai `@Immutable`.

## [1.3.0] - 2026-12-02

### Added
- **Network Stabilizer** (`NetworkStabilizer.kt`): Wi-Fi Low-Latency Lock (tanpa Shizuku), matikan scan Wi-Fi latar belakang, Background Data Guard (`netpolicy restrict-background` + whitelist UID game & FramePulse), Quick Private DNS (Default / Cloudflare / Google + pulihkan). Semua state asli disimpan di `Prefs` sebelum diubah dan dipulihkan otomatis (termasuk setelah proses mati). Mengurangi lonjakan ping & jitter, tidak mengubah rute ISP.
- **Live Ping & Jitter (ms)**: probe TCP ringan (1.1.1.1:443 → fallback 8.8.8.8:443, tiap ~2,5 dtk, `Dispatchers.IO`) tampil di HUD, tab Monitor, dan toggle Sensors.
- **Game Launcher** (tab Games): deteksi game otomatis (`CATEGORY_GAME`) + tambah manual, mode per game (Auto Best / Max Performance / Balanced), 1-tap Mainkan (Game Mode + refresh rate + animator 0.5 → Network Stabilizer → HUD → buka game) dan **auto-restore** saat keluar game (debounce ±5 dtk).
- **HUD Posisi Bebas**: HUD bisa diletakkan di titik mana pun, posisi Portrait & Landscape disimpan terpisah sebagai fraksi layar, `scaledTouchSlop`, clamp aman + dukungan notch, snap-ke-tepi kini opsional (default OFF), tombol Reset Posisi HUD.

### Changed
- **Redesign UI/UX Modern**: sinkronisasi penuh token tema (`LocalAppTheme`) di semua kartu/chip/switch, animasi mikrointeraksi pegas (`tactileClickable`), transisi antar-tab halus (`AnimatedContent`), bar metrik meluncur halus (`SmoothMetricBar`), bahasa ikon bergaya Lucide, dan perapihan tab Setup & Games.
- **100% Gratis Selamanya Tanpa Langganan**: seluruh kode paywall (`isPro`, `ProLicenseManager`, `ProTagPill`, kunci lisensi, QRIS) dihapus total; ke-7 tema warna, 5 aksen neon HUD, sensor telemetri, dan Shizuku Tweaks terbuka gratis. Dukungan sukarela dipusatkan di `SupportConfig.TAKO_SUPPORT_URL` ([Tako ☕](https://tako.id/Lazyperson)).
- **Pure-Skill Leaderboard API (`backend/cloudflare_worker.js`)**: endpoint lisensi/pembayaran dihapus; leaderboard diperketat (email wajib valid, batas payload & durasi, bukti SHA-256 anti-cheat, proteksi nickname anti-griefing). Terverifikasi dengan `node backend/test_worker.mjs`.

## [1.2.3] - 2026-11-25

### Security & Stability
- **Unified Safe `ShizukuShell` Engine:** Sanitasi ketat nama paket, pemeriksaan izin Shizuku penuh (`pingBinder` + `checkSelfPermission`), penggabungan stream `stdout`/`stderr` bebas *pipe deadlock*, serta *timeout watchdog* otomatis.
- **Android 14–16 Overlay & Service Hardening:** Perbaikan *early-exit* Foreground Service, proteksi *multi-instance lifecycle race*, penghapusan `am kill-all` pada Quick Boost, serta pemindahan seluruh operasi ekspor CSV/PNG & MediaStore ke `Dispatchers.IO`.
- **Multi-Process Crash Guard & Manifest Hardening:** Penyimpanan log crash berbasis file yang aman lintas proses, pencegahan *crash loop* pada proses `:crash`, serta aturan `usesCleartextTraffic="false"` & *backup exclusion*.

### Telemetry & UX Improvements
- **Live 1% Low FPS & Hardware Thermal Throttling:** Perhitungan *rolling* 1% Low FPS langsung dari `SurfaceFlinger` dan pembacaan status termal perangkat keras via `PowerManager` di Android 10–16.
- **Accurate Game-Only Auto-Show HUD:** Deteksi aplikasi *foreground* yang presisi di One UI / Android 16 (`ApplicationInfo.CATEGORY_GAME` + aktif `SurfaceView`) sehingga HUD langsung bersembunyi saat kembali ke *Home Screen*.
- **Full EN/ID Localization & Synced Setup Layout:** Lokalisasi penuh Bahasa Inggris & Indonesia di seluruh layar, perapihan struktur kartu tab Setup, serta *live global typography* & perbandingan delta sesi benchmark (`Δ FPS` / `Δ Temp`).

## [1.2.0] - 2026-11-24

### Added
- **Shizuku Pro Tweaks (Non-Root):** Smart Standby Bucket (`restricted` untuk app latar belakang berat), Refresh Rate Lock (`Auto / 60Hz / 90Hz`), Gaming Visual Mode (Blur OFF & Animasi `0.5x`), Deep ART Compile (`speed`) + Trim Cache khusus game, serta tombol **1-Tap Reset Tweaks** & **Smart Shizuku Redirect**.
- **HUD Thermal Warning:** Peringatan otomatis di layar HUD saat suhu baterai menyentuh `>= 42.0°C`.
- **Quick Collapse HUD:** Ketuk dua kali (*Double-Tap*) pada *floating HUD* untuk beralih instan ke mode Mini dengan *haptic feedback*.
- **Auto-Show HUD Khusus Game:** Otomatis sembunyi di *Home screen* / *Launcher* dan muncul kembali saat masuk ke game.
- **Benchmark Pro & Export:** Metrik Frametime (`ms`), Stutter Counter, Stabilitas (`%`), **Export CSV** ke `Download/FramePulse/`, dan **Simpan Card PNG** (1080×640) ke Galeri.
- **First-Launch Language Picker & What's New Popup:** Pilihan bahasa (English-first) saat pertama kali install, dan popup *"What's New"* otomatis khusus saat update dari versi lama (bisa dibuka ulang dari footer versi di tab Setup).
- **Pro Update Checker:** Popup update dengan *Markdown cleaner*, ukuran APK, tanggal rilis, opsi **Lewati Versi Ini**, dan tombol cek manual.

## [1.1.0] - Session Insights & HUD Presets
- **Benchmark History & Delta Comparison (`BenchmarkHistoryStore`):** Menyimpan hingga 20 sesi benchmark lokal dengan perhitungan selisih `Δ Avg FPS`, `Δ 1% Low`, dan `Δ Peak °C`.
- **HUD Density Modes (`HudPresetManager`):** Dukungan mode `COMPACT` dan `DETAILED` serta penyimpanan profil per game.

## [1.0.1] - Maintenance & Experience Update
- **In-App Update Checker:** Pengecekan otomatis rilis stabil terbaru di GitHub Releases.
- **Benchmark Recorder untuk Semua User:** Fitur rekam sesi benchmark terbuka gratis untuk semua pengguna.
- **HUD Quick Record:** Tombol `REC` cepat langsung di floating HUD.

## [1.0.0] - Stable Release
- **Capability Engine:** Tampilan transparan status kemampuan perangkat Tier 1 (Standard) & Tier 2 (Shizuku).
- **SurfaceFlinger & Thermal Telemetry:** Pemantauan FPS, Frame Time, CPU/GPU, RAM, suhu baterai, daya (Watt), dan jaringan secara real-time.
- **HUD Studio & Performance Engine:** Kustomisasi gaya HUD, *Bezier Sparkline*, *Touch-Through Lock*, Android Game Mode, dan Power HAL Fixed Performance dengan Auto-Thermal Guard.
