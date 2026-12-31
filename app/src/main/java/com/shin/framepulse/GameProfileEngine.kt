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
    val summaryEn: String,
    val summaryJa: String = summaryEn,
    val summaryEs: String = summaryEn,
    val summaryPt: String = summaryEn
) {
    val summary: String
        get() = AppStrings.pick(
            en = summaryEn,
            id = summaryId,
            ja = summaryJa,
            es = summaryEs,
            pt = summaryPt
        )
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
            summaryEn = "Perf Mode • Native Res • Anti-stutter on peek/smoke",
            summaryJa = "性能モード • ネイティブ解像度 • ピーク/スモーク時のカクつき防止",
            summaryEs = "Modo Rend. • Res. nativa • Sin tirones en peek/humos",
            summaryPt = "Modo Desemp. • Res. nativa • Sem engasgos em peek/fumaça"
        ),
        GamePreset(
            id = "mlbb",
            name = "Mobile Legends (MLBB)",
            packages = listOf("com.mobile.legends"),
            downscale = "disable",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • Stabil saat war 5v5",
            summaryEn = "Perf Mode • Native Res • Stable in 5v5 teamfights",
            summaryJa = "性能モード • ネイティブ解像度 • 5v5集団戦でも安定",
            summaryEs = "Modo Rend. • Res. nativa • Estable en peleas 5v5",
            summaryPt = "Modo Desemp. • Res. nativa • Estável em lutas 5v5"
        ),
        GamePreset(
            id = "ff",
            name = "Free Fire / FF Max",
            packages = listOf("com.dts.freefireth", "com.dts.freefiremax"),
            downscale = "disable",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • Tajam jarak jauh & low latency",
            summaryEn = "Perf Mode • Native Res • Crisp long-range & low latency",
            summaryJa = "性能モード • ネイティブ解像度 • 遠距離も鮮明＆低遅延",
            summaryEs = "Modo Rend. • Res. nativa • Nitidez lejana y baja latencia",
            summaryPt = "Modo Desemp. • Res. nativa • Nitidez à distância e baixa latência"
        ),
        GamePreset(
            id = "pubg",
            name = "PUBG Mobile",
            packages = listOf("com.tencent.ig", "com.pubg.imobile"),
            downscale = "disable",
            targetFps = 60,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • Adem buat match 30 menit",
            summaryEn = "Perf Mode • Native Res • Cooler for 30-min matches",
            summaryJa = "性能モード • ネイティブ解像度 • 30分マッチでも発熱抑制",
            summaryEs = "Modo Rend. • Res. nativa • Más fresco en partidas de 30 min",
            summaryPt = "Modo Desemp. • Res. nativa • Mais frio em partidas de 30 min"
        ),
        GamePreset(
            id = "hok",
            name = "Honor of Kings (HOK)",
            packages = listOf("com.levelinfinite.sgameGlobal"),
            downscale = "disable",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "Mode Perf • Native Res • 90 FPS smooth teamfight",
            summaryEn = "Perf Mode • Native Res • Smooth 90 FPS teamfights",
            summaryJa = "性能モード • ネイティブ解像度 • 90 FPSで滑らかな集団戦",
            summaryEs = "Modo Rend. • Res. nativa • Peleas fluidas a 90 FPS",
            summaryPt = "Modo Desemp. • Res. nativa • Lutas fluidas a 90 FPS"
        ),
        GamePreset(
            id = "genshin",
            name = "Genshin Impact",
            packages = listOf("com.miHoYo.GenshinImpact"),
            downscale = "disable",
            targetFps = 60,
            gameMode = "battery",
            summaryId = "Thermal Saver • Native Res • Cegah overheat & throttling",
            summaryEn = "Thermal Saver • Native Res • Prevent overheat & throttling",
            summaryJa = "省熱モード • ネイティブ解像度 • 発熱とスロットリングを防止",
            summaryEs = "Ahorro térmico • Res. nativa • Evita sobrecalentamiento",
            summaryPt = "Economia térmica • Res. nativa • Evita superaquecimento"
        )
    )

    val allKnownGamePackages: Set<String> = presets.flatMap { it.packages }.toSet()

    fun buildApplyScript(preset: GamePreset): String {
        val modeNum = if (preset.gameMode == "battery") 3 else 2
        val modeName = if (preset.gameMode == "battery") "battery" else "performance"
        val fps = preset.targetFps.coerceIn(30, 240)

        return buildString {
            // Only configure installed packages; global animation scales are snapshotted & applied separately (#06).
            // Always keep downscale disabled so One UI / Android 14-16 games never crop or zoom.
            append("found=0; ok=0; ")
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
