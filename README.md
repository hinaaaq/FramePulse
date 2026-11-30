<p align="center">
  <img src="docs/banner.svg" alt="FramePulse Banner" width="100%" />
</p>

<p align="center">
  <a href="https://github.com/hinaaaq/FramePulse/releases/latest">
    <img src="https://img.shields.io/github/v/release/hinaaaq/FramePulse?label=Release&color=10B981&style=for-the-badge" alt="Latest Release" />
  </a>
  <a href="https://github.com/hinaaaq/FramePulse/releases">
    <img src="https://img.shields.io/github/downloads/hinaaaq/FramePulse/total?label=Downloads&color=38BDF8&style=for-the-badge" alt="Total Downloads" />
  </a>
  <a href="https://github.com/hinaaaq/FramePulse/actions">
    <img src="https://img.shields.io/github/actions/workflow/status/hinaaaq/FramePulse/build.yml?label=CI%20Build&style=for-the-badge" alt="CI Build" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9336)-0F172A?style=for-the-badge&logo=android&logoColor=3DDC84" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
</p>

<p align="center">
  <a href="https://github.com/hinaaaq/FramePulse/releases/latest"><strong>⬇ Download Latest APK (Free)</strong></a>
  &nbsp;·&nbsp;
  <a href="#device-capabilities">Capabilities</a>
  &nbsp;·&nbsp;
  <a href="#cara-pasang--upgrade">Cara Pasang</a>
  &nbsp;·&nbsp;
  <a href="SECURITY.md">Keamanan &amp; VirusTotal</a>
  &nbsp;·&nbsp;
  <a href="CHANGELOG.md">Changelog</a>
</p>

---

## Ringkasan

**FramePulse** adalah utilitas telemetri performa dan *floating HUD* untuk Android yang dibangun dengan **Kotlin**, **Jetpack Compose**, dan **Shizuku (`UID 2000`)** — tanpa memerlukan akses root.

Berbeda dari aplikasi *game booster* yang penuh klaim palsu (*placebo*), iklan, atau memaksa `am kill-all`, FramePulse hanya mengeksekusi API sistem Android yang nyata dan menampilkan status kemampuan perangkat secara transparan.

### Keunggulan Utama
- **Network Stabilizer, Live Ping/Jitter, Game Launcher 1-tap & HUD posisi bebas:** Wi-Fi Low-Latency Lock, Background Data Guard & Private DNS (via Shizuku), ping/jitter live di HUD, tab Games dengan auto-restore saat keluar game, dan HUD yang bebas diletakkan di mana saja (Portrait/Landscape terpisah).
- **100% Gratis Selamanya & Tanpa Langganan (Android 16 Ready):** Seluruh metrik HUD (FPS, 1% Low, CPU, GPU, RAM, Watt, Net), 7 tema warna aplikasi, 5 aksen neon HUD, grafik real-time, Shizuku Tweaks, dan Preset Per-Game terbuka gratis 100% tanpa iklan dan tanpa paywall — termasuk parser `SurfaceFlinger` khusus Android 16 (API 36).
- **Capability Engine Transparan:** Menampilkan status kemampuan perangkat secara langsung (`Android API ✓`, `Shizuku ✓`, `SurfaceFlinger ✓`, `Game Mode ✓`).
- **Update Tanpa Uninstall:** Semua rilis resmi ditandatangani dengan *release keystore* permanen. Saat ada versi baru, cukup install langsung menimpa versi lama — pengaturan HUD, tema, dan riwayat benchmark tetap aman.
- **Verifikasi Integritas Terbuka:** Setiap rilis disertai **SHA-256 Checksum** (`SHA256SUMS.txt`) dan tautan cek **VirusTotal** langsung dari pipeline GitHub Actions.
- **Verified Benchmark & Leaderboard:** Input manual FPS/suhu dikunci total; skor global diambil murni dari performa hasil *Session Benchmark Recorder* asli (minimal 15 detik) dengan validasi integritas di server.

---

## Device Capabilities

FramePulse menyesuaikan fitur secara otomatis sesuai izin yang aktif di perangkat:

| Kemampuan & Fitur | Tier 1 — Standard | Tier 2 — Shizuku (`UID 2000`) |
| :--- | :---: | :---: |
| Floating HUD Overlay + 4 Gaya Visual (*Glass, Pill, Deck, Minimal*) | ✓ | ✓ |
| Semua 7 Tema Warna Global + 5 Aksen Neon HUD | ✓ | ✓ |
| Frame Pacing via Android Choreographer | ✓ | ✓ |
| Suhu Baterai, Daya (Watt/mA), RAM & Network I/O | ✓ | ✓ |
| Quick Settings Tile, Touch-Through Lock & Snap-to-Edge | ✓ | ✓ |
| **SurfaceFlinger** Frame Timing & 1% Low | — | ✓ |
| **Android Game Mode** & Preset Per-Game (Downscale + Target FPS) | — | ✓ |
| **Power HAL** Fixed Performance + Auto-Thermal Guard | — | ✓ |
| **ART Compiler** (`speed-profile` / `speed` per-paket) | — | ✓ |

---

## Arsitektur Sistem

```mermaid
flowchart LR
    A[FramePulse App<br/>Kotlin + Compose] -->|Tier 1 Standard| B[Android APIs<br/>Choreographer · Battery · RAM]
    A -->|Tier 2 Shizuku UID 2000| C[System Services<br/>SurfaceFlinger · GameManager · PowerHAL]
    A -->|Overlay Service| D[Floating HUD<br/>Sparkline · Touch-Through]
    A -->|HTTPS / SHA-256 Proof| E[Cloudflare Workers<br/>Verified Global Leaderboard]
```

---

## Cara Pasang & Upgrade

1. Buka halaman [**GitHub Releases**](https://github.com/hinaaaq/FramePulse/releases/latest) dan unduh file **`FramePulse-v*-signed.apk`** terbaru.
2. Pasang APK seperti biasa, lalu aktifkan izin **Floating Overlay** di tab **Setup**.
3. *(Opsional — direkomendasikan)* Pasang dan jalankan [**Shizuku**](https://shizuku.rikka.app/), lalu hubungkan di tab **Setup** untuk mengaktifkan telemetri Tier 2 (`SurfaceFlinger` FPS, 1% Low, dan Tweaks).

> **Upgrade Tanpa Kehilangan Data:** Seluruh rilis resmi memakai tanda tangan digital permanen. Untuk update ke versi berikutnya, cukup unduh dan install langsung tanpa uninstall.

---

## Pertanyaan Umum (FAQ)

<details>
<summary><strong>Apakah FramePulse membutuhkan Root?</strong></summary>
<br/>
Tidak. FramePulse berjalan 100% tanpa root. Fitur lanjutan (SurfaceFlinger, Game Mode, Power HAL) menggunakan jembatan resmi <a href="https://shizuku.rikka.app/">Shizuku</a> dengan hak akses ADB Shell (<code>UID 2000</code>).
</details>

<details>
<summary><strong>Apakah aman untuk Samsung One UI / Stock Android?</strong></summary>
<br/>
Aman. FramePulse tidak menjalankan <code>am kill-all</code>, tidak memodifikasi partisi sistem, dan menyertakan <strong>Auto-Thermal Guard</strong> yang otomatis menonaktifkan Fixed Performance HAL jika suhu mencapai batas aman (41°C / 43°C / 45°C).
</details>

<details>
<summary><strong>Bagaimana cara memastikan file APK asli dan bebas virus?</strong></summary>
<br/>
APK dibangun langsung oleh <strong>GitHub Actions</strong> dari source code di repositori ini. Kamu dapat mencocokkan hash <code>SHA-256</code> di file <code>SHA256SUMS.txt</code> dan memeriksa hasil pemindaian langsung lewat tautan <strong>VirusTotal</strong> di setiap halaman rilis.
</details>

<details>
<summary><strong>Apakah semua fitur &amp; tema FramePulse benar-benar gratis?</strong></summary>
<br/>
Ya, <strong>100% gratis selamanya tanpa langganan dan tanpa iklan</strong>. Seluruh fitur HUD, sensor, tema warna, Shizuku Tweaks, hingga ekspor Benchmark CSV/PNG sudah terbuka penuh untuk semua pengguna. Jika ingin traktir developer beli jajan secara sukarela, tersedia tautan <a href="https://tako.id/Lazyperson">Tako (Traktir Dev Buat Jajan ☕)</a>.
</details>

---

## Dukung Developer (Sukarela) & Lisensi

Jika FramePulse bermanfaat buat sesi gaming kamu, kamu bisa mentraktir developer buat beli jajan lewat [**Tako — Traktir Dev Buat Jajan ☕**](https://tako.id/Lazyperson).

Hak Cipta © 2026 **Shin ([@hinaaaq](https://github.com/hinaaaq))**. Lihat file [LICENSE](LICENSE) untuk detail lisensi dan [SECURITY.md](SECURITY.md) untuk kebijakan keamanan.

## Tampilan & Hasil Benchmark Nyata

Contoh keluaran **Verified Flex Card** hasil rekaman sesi benchmark nyata pada perangkat **Samsung Galaxy A24 (`SM-A245F`)**:

- **87 FPS** rata-rata dengan **1% Low: 83 FPS** dan suhu puncak **38°C** pada sesi rekaman 17 detik (*Valorant Mobile*).
- Terverifikasi tanpa input skor manual dan siap dibagikan langsung ke komunitas maupun **Global Leaderboard**.

