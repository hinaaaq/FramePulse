package com.shin.framepulse

import androidx.compose.runtime.Immutable

@Immutable
data class GamePreset(
    val id: String,
    val name: String,
    val packages: List<String>,
    val downscale: String,
    val targetFps: Int,
    val gameMode: String,
    val summaryId: String,
    val summaryEn: String
) {
    val summary: String
        get() = if (AppStrings.resolveLangCode() == "id") summaryId else summaryEn
}

object GameProfileEngine {
    val presets = listOf(
        GamePreset(
            id = "valm",
            name = "Valorant Mobile",
            packages = listOf("com.tencent.tmgp.codev", "com.riotgames.valorant.mobile"),
            downscale = "disable",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • Anti-stutter saat peek/smoke",
            summaryEn = "Perf Mode • Native Res • Anti-stutter on peek/smoke"
        ),
        GamePreset(
            id = "mlbb",
            name = "Mobile Legends (MLBB)",
            packages = listOf("com.mobile.legends"),
            downscale = "disable",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • Stabil saat war 5v5",
            summaryEn = "Perf Mode • Native Res • Stable in 5v5 teamfights"
        ),
        GamePreset(
            id = "ff",
            name = "Free Fire / FF Max",
            packages = listOf("com.dts.freefireth", "com.dts.freefiremax"),
            downscale = "disable",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • Tajam jarak jauh & low latency",
            summaryEn = "Perf Mode • Native Res • Crisp long-range & low latency"
        ),
        GamePreset(
            id = "pubg",
            name = "PUBG Mobile",
            packages = listOf("com.tencent.ig", "com.pubg.imobile"),
            downscale = "disable",
            targetFps = 60,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • Adem buat match 30 menit",
            summaryEn = "Perf Mode • Native Res • Cooler for 30-min matches"
        ),
        GamePreset(
            id = "hok",
            name = "Honor of Kings (HOK)",
            packages = listOf("com.levelinfinite.sgameGlobal"),
            downscale = "disable",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • 90 FPS smooth teamfight",
            summaryEn = "Perf Mode • Native Res • Smooth 90 FPS teamfights"
        ),
        GamePreset(
            id = "genshin",
            name = "Genshin Impact",
            packages = listOf("com.miHoYo.GenshinImpact"),
            downscale = "disable",
            targetFps = 60,
            gameMode = "battery",
            summaryId = "Thermal Saver • Native Res • Cegah overheat & throttling",
            summaryEn = "Thermal Saver • Native Res • Prevent overheat & throttling"
        )
    )

    val allKnownGamePackages: Set<String> = presets.flatMap { it.packages }.toSet()

    fun buildApplyScript(preset: GamePreset): String {
        val modeNum = if (preset.gameMode == "battery") 3 else 2
        val modeName = if (preset.gameMode == "battery") "battery" else "performance"
        val fps = preset.targetFps.coerceIn(30, 144)

        return buildString {
            // Use 0.5x instead of 0x so ValueAnimator-dependent UIs/games never freeze.
            // Always keep downscale disabled so One UI / Android 14-16 games never crop or zoom.
            append("found=0; ok=0; ")
            append("settings put global window_animation_scale 0.5 >/dev/null 2>&1; ")
            append("settings put global transition_animation_scale 0.5 >/dev/null 2>&1; ")
            append("settings put global animator_duration_scale 0.5 >/dev/null 2>&1; ")
            for (rawPkg in preset.packages) {
                val pkg = ShizukuShell.sanitizePackage(rawPkg)
                if (pkg.isEmpty()) continue
                append("if pm path '$pkg' >/dev/null 2>&1; then ")
                append("found=$((found+1)); ")
                append("device_config delete game_overlay '$pkg' >/dev/null 2>&1; ")
                append("cmd game mode $modeName '$pkg' >/dev/null 2>&1 && ok=$((ok+1)); ")
                append("cmd game set --mode $modeNum --downscale disable --fps $fps '$pkg' >/dev/null 2>&1 && ok=$((ok+1)); ")
                append("fi; ")
            }
            append("echo \"\$found:\$ok\"")
        }
    }

    fun buildResetScript(preset: GamePreset): String {
        return buildString {
            append("settings put global window_animation_scale 1.0 >/dev/null 2>&1; ")
            append("settings put global transition_animation_scale 1.0 >/dev/null 2>&1; ")
            append("settings put global animator_duration_scale 1.0 >/dev/null 2>&1; ")
            for (rawPkg in preset.packages) {
                val pkg = ShizukuShell.sanitizePackage(rawPkg)
                if (pkg.isEmpty()) continue
                append("if pm path '$pkg' >/dev/null 2>&1; then ")
                append("device_config delete game_overlay '$pkg' >/dev/null 2>&1; ")
                append("cmd game mode standard '$pkg' >/dev/null 2>&1; ")
                append("cmd game set --mode 1 --downscale disable '$pkg' >/dev/null 2>&1; ")
                append("fi; ")
            }
            append("true")
        }
    }
}
