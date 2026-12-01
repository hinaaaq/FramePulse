# Changelog

## [1.2.4] - 2026-12-01

### Added
- **Network Stabilizer** (`NetworkStabilizer.kt`): Wi-Fi Low-Latency Lock (tanpa Shizuku), matikan scan Wi-Fi latar belakang, Background Data Guard (`netpolicy restrict-background` + whitelist UID game & FramePulse), Quick Private DNS (Default / Cloudflare / Google + pulihkan). Semua state asli disimpan di `Prefs` sebelum diubah dan dipulihkan otomatis (termasuk setelah proses mati). Mengurangi lonjakan ping & jitter — tidak mengubah rute ISP.
- **Live Ping & Jitter (ms)**: probe TCP ringan (1.1.1.1:443 → fallback 8.8.8.8:443, tiap ~2,5 dtk, `Dispatchers.IO`) tampil di HUD, tab Monitor, dan toggle Sensors.
- **Game Launcher** (tab Games): deteksi game otomatis (`CATEGORY_GAME`) + tambah manual, mode per game (Auto Best / Max Performance / Balanced), 1-tap Mainkan (Game Mode + refresh rate + animator 0.5 → Network Stabilizer → HUD → buka game) dan **auto-restore** saat keluar game (debounce ±5 dtk).
- **HUD Posisi Bebas**: HUD bisa diletakkan di titik mana pun, posisi Portrait & Landscape disimpan terpisah sebagai fraksi layar, `scaledTouchSlop`, clamp aman + dukungan notch, snap-ke-tepi kini opsional (default OFF), tombol Reset Posisi HUD.

### Changed
- Sisa kode paywall (`isPro`, `ProLicenseManager`, `ProTagPill`, kunci lisensi) dihapus; URL Tako dipusatkan di `SupportConfig.TAKO_SUPPORT_URL`.
- Worker: endpoint `/api/check` dihapus; leaderboard diperketat (email wajib valid, batas payload & durasi, nickname tidak bisa dibajak walau skor lebih tinggi). Tes: `node backend/test_worker.mjs`.

### Draft notes (100% Free)

### 100% Free Edition & Simplified Backend
- **100% Gratis Selamanya Tanpa Langganan:** Seluruh langganan berbayar, paket harga, kunci lisensi, dan pembayaran QRIS dihapus total — ke-7 tema warna aplikasi, ke-5 aksen neon HUD, sensor telemetri, dan Shizuku Tweaks kini **100% gratis** untuk semua pengguna.
- **Dukungan Sukarela Tako ☕:** Menambahkan tombol ringan & sukarela *"Traktir Dev Buat Jajan (Tako) ☕"* di halaman utama, Setup, dan About tanpa memaksa login Google.
- **Pure-Skill Leaderboard API:** Menyederhanakan Cloudflare Worker khusus *Verified Global Leaderboard* murni berbasis performa perangkat keras (`SHA-256` anti-cheat proof + proteksi *nickname* anti-griefing, tanpa bonus skor berbayar).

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

## [1.1.0] — Session Insights & HUD Presets
- **Benchmark History & Delta Comparison (`BenchmarkHistoryStore`):** Menyimpan hingga 20 sesi benchmark lokal dengan perhitungan selisih `Δ Avg FPS`, `Δ 1% Low`, dan `Δ Peak °C`.
- **HUD Density Modes (`HudPresetManager`):** Dukungan mode `COMPACT` dan `DETAILED` serta penyimpanan profil per game.

## [1.0.1] — Maintenance & Experience Update
- **In-App Update Checker:** Pengecekan otomatis rilis stabil terbaru di GitHub Releases.
- **Benchmark Recorder untuk Semua User:** Fitur rekam sesi benchmark terbuka gratis untuk semua pengguna.
- **HUD Quick Record:** Tombol `REC` cepat langsung di floating HUD.

## [1.0.0] — Stable Release
- **Capability Engine:** Tampilan transparan status kemampuan perangkat Tier 1 (Standard) & Tier 2 (Shizuku).
- **SurfaceFlinger & Thermal Telemetry:** Pemantauan FPS, Frame Time, CPU/GPU, RAM, suhu baterai, daya (Watt), dan jaringan secara real-time.
- **HUD Studio & Performance Engine:** Kustomisasi gaya HUD, *Bezier Sparkline*, *Touch-Through Lock*, Android Game Mode, dan Power HAL Fixed Performance dengan Auto-Thermal Guard.
