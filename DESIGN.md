# FramePulse Design System (`DESIGN.md`)

> Reading this as: Android system telemetry & floating HUD utility for mobile gamers and power users, in a precision instrument Slate-Clean language, dial `ENERGY 2 / RHYTHM 2 / MOTION 1`.

## 1. Identity & Liveliness Dials

- **Dial:** `ENERGY 2 / RHYTHM 2 / MOTION 1`
- **Identity Motif:** The frame-pulse waveform (`FramePulseLogoMark` and the cubic Bezier `ComposeSparkline` with its dashed 60 FPS reference line) paired with tabular monospace numerals (`fontFeatureSettings = "tnum"`).
- **One Focal Point Per Screen:**
  - **Monitor Overview:** The `52.sp` (`-1.5.sp` tracking) live FPS readout and sparkline deck.
  - **Apps & Games:** The primary `Launch` action on each installed app/game profile.
  - **HUD Studio:** The 1:1 live overlay stage (`HudLivePreviewBox`).
  - **Sensors:** The unboxed preset selector above grouped live sensor switches.
  - **Settings:** Actionable permission cards (`Overlay`, `Shizuku`, `Home Widget`).

## 2. Palette & Contrast Architecture

- **Why Dark-First (`R-21`):** FramePulse calibrates floating overlays meant to sit over dark game viewports while minimizing OLED power draw during long telemetry sessions. Users can switch across 7 public themes (plus 2 owner themes) and 3 Home Screen widget surfaces including **Frosted Light** (`R-34`).
- **Active Screen Palette Cap (`R-29`):**
  - **2 Core Neutral Surfaces:** `theme.bgDark` (ground plane) and `theme.cardBg` / `theme.surfaceElevated` (container plane), separated by `1.dp` `theme.borderSubtle`.
  - **1 Deliberate Theme Accent:** `theme.accent` (default `#60A5FA` on Slate Clean) marks active tabs, selected chips, primary CTAs, and live metric bars.
  - **3 Semantic Threshold Signals (state-only, never decorative):**
    - `EmeraldNeon` (`#34D399`): verified/connected state, charging indicator, or low ping (`<= 60 ms`).
    - `AmberVolt` (`#FBBF24`): thermal caution (`>= 38°C`), moderate ping (`61–120 ms`), or reset caution.
    - `CrimsonAccent` (`#FB7185`): thermal throttling (`>= 42°C`), severe frame drop (`< 30 FPS`), high ping (`> 120 ms`), or active stop/recording trigger.
- **WCAG AA Contrast Floor (`R-25`):**
  - Every normal-size text pairing (`TextPrimary` `#F8FAFC`, `TextSecondary` `#B0BEC5`, `TextMuted` `#94A3B8`, and `theme.accent`) maintains **`>= 4.5:1`** contrast across `bgDark`, `cardBg`, and `surfaceElevated` in all shipped themes, verified via `antislop-human/contrast-check.py`.
  - Button foregrounds use `contrastOn(bg)` at the WCAG 2.x relative-luminance crossover (`L > 0.18 -> #060A12`, else `#F8FAFC`).

## 3. Written Design Decisions (`R-31`)

- **Typography (`R-06`):** Sans-serif UI copy keeps settings scannable in 5 languages, while tabular monospace (`tnum`) is reserved strictly for live numeric telemetry, clock speeds, and package identifiers so digits never jitter horizontally.
- **Border Radius Scale (`R-11`):** `16.dp` for primary section cards, `11.dp-12.dp` for buttons and input fields, `9.dp-10.dp` for segmented tabs and toggle rows, and `6.dp-7.dp` for compact status tags, avoiding uniform pill shapes across distinct component roles.
- **Elevation & Glow Cap (`R-12`, `R-13`):** Cards sit flat on `bgDark` with `1.dp` structural borders (`0.dp` shadow) to keep GPU overdraw minimal; the `1.5.dp` top `accentGlow` hairline is capped at **one focal card per screen**.
- **Section Rhythm (`R-05`, `R-14`):** Monitor mixes a 2×2 command grid, a full-width hero FPS deck, a 2-column `IntrinsicSize.Min` hardware cluster, and a 2×2 capability matrix; Sensors and Settings pair unboxed control strips and flat informational callouts with grouped cards.
- **Iconography (`R-04`):** Custom `Canvas` vector glyphs depict literal hardware concepts (ECG pulse, CPU die, thermometer, RAM module, dual-arrow network I/O, gamepad, sliders) with zero external icon-font bloat or decorative emoji.
- **Motion & Accessibility (`R-03`, `R-19`, `R-32`, `R-39`):** Every interactive control meets a `44.dp–48.dp` minimum touch target, preserves Material focus/ripple indication for keyboard/D-Pad navigation, exposes explicit `Role` and `contentDescription` semantics, avoids endless idle pulse loops, and honors Android's system `ANIMATOR_DURATION_SCALE == 0f` reduced-motion setting.
