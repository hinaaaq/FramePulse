package com.shin.framepulse

import android.app.ActivityManager
import android.content.Context
import java.util.Locale
import kotlin.math.roundToInt

data class BoostResult(
    val ramFreedMb: Int,
    val gameModeApplied: Boolean,
    val fixedPerfApplied: Boolean,
    val targetPackage: String,
    val summaryMessage: String
)

object GameBooster {

    @Volatile var isFixedPerfActive: Boolean = false
        private set

    @Volatile var isThermalCooldown: Boolean = false
        private set

    @Volatile var lastBoostSummary: String = ""
        private set

    private fun getAvailableRamMb(context: Context): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return (mi.availMem / (1024L * 1024L)).toInt()
    }

    fun resolveTargetGamePackage(): String {
        val live = ShizukuShell.sanitizePackage(TelemetryHub.activeForegroundPkg)
        if (live.isNotEmpty() && !isSystemOrSelfPkg(live)) {
            Prefs.lastGamePackage = live
            return live
        }
        return ShizukuShell.sanitizePackage(Prefs.lastGamePackage)
    }

    fun isSystemOrSelfPkg(pkg: String): Boolean {
        return pkg == "com.shin.framepulse" ||
            pkg.startsWith("com.android.systemui") ||
            pkg.contains("launcher", ignoreCase = true) ||
            pkg.contains("trebuchet", ignoreCase = true) ||
            pkg == "com.android.settings" ||
            pkg == "moe.shizuku.privileged.api"
    }

    fun runQuickBoost(
        context: Context,
        targetPkgRaw: String = resolveTargetGamePackage(),
        enableFixedPerf: Boolean = Prefs.turboFixedPerf
    ): BoostResult {
        val beforeMb = getAvailableRamMb(context)
        val pkg = ShizukuShell.sanitizePackage(targetPkgRaw)

        if (!ShizukuShell.isReady()) {
            val msg = AppStrings.pick(
                en = "Enable & grant Shizuku first for Game Turbo",
                id = "Aktifkan & izinkan Shizuku dulu untuk Game Turbo",
                ja = "ゲームターボを使うにはShizukuを有効化・許可してください",
                es = "Activa y autoriza Shizuku primero para Game Turbo",
                pt = "Ative e autorize o Shizuku primeiro para o Game Turbo"
            )
            lastBoostSummary = msg
            return BoostResult(0, false, false, pkg, msg)
        }

        // Trim package caches instead of 'am kill-all', which respawns One UI services.
        ShizukuShell.exec("pm trim-caches 512M >/dev/null 2>&1; true", timeoutMs = 12_000L)

        var gameModeOk = false
        if (pkg.isNotEmpty() && !isSystemOrSelfPkg(pkg)) {
            gameModeOk = applyGameModeForPackage(pkg)
        }

        var fixedPerfOk = false
        val curTemp = TelemetryHub.latest.batteryTempC
        if (enableFixedPerf) {
            if (curTemp >= Prefs.turboThermalLimitC) {
                isThermalCooldown = true
                setFixedPerformanceMode(false)
            } else {
                isThermalCooldown = false
                fixedPerfOk = setFixedPerformanceMode(true)
            }
        }

        val afterMb = getAvailableRamMb(context)
        val freed = (afterMb - beforeMb).coerceAtLeast(0)

        val parts = mutableListOf<String>()
        if (freed > 0) parts.add("RAM +${freed}MB") else parts.add("Trim OK")
        if (gameModeOk) parts.add("GameMode: Perf")
        if (fixedPerfOk) parts.add("PerfHAL: ON")
        else if (enableFixedPerf && isThermalCooldown) parts.add("Cooldown >=${Prefs.turboThermalLimitC.roundToInt()}°C")

        val summary = parts.joinToString(" • ")
        lastBoostSummary = summary
        return BoostResult(
            ramFreedMb = freed,
            gameModeApplied = gameModeOk,
            fixedPerfApplied = fixedPerfOk,
            targetPackage = pkg,
            summaryMessage = summary
        )
    }

    fun applyGameModeForPackage(pkgRaw: String): Boolean {
        val pkg = ShizukuShell.sanitizePackage(pkgRaw)
        if (pkg.isEmpty() || !ShizukuShell.isReady()) return false
        val (c1, out1) = ShizukuShell.exec("cmd game mode performance '$pkg'", timeoutMs = 8_000L)
        if (c1 && !out1.contains("error", ignoreCase = true) && !out1.contains("unknown", ignoreCase = true)) {
            return true
        }
        val (c2, out2) = ShizukuShell.exec("cmd game set --mode performance '$pkg'", timeoutMs = 8_000L)
        return c2 && !out2.contains("error", ignoreCase = true) && !out2.contains("unknown", ignoreCase = true)
    }

    fun setFixedPerformanceMode(enable: Boolean): Boolean {
        if (!ShizukuShell.isReady()) {
            if (!enable) isFixedPerfActive = false
            return false
        }
        if (enable) {
            // Persist before calling Power HAL so an unexpected process kill can still recover (#05).
            runCatching { Prefs.fixedPerfModified = true }
        }
        val flag = if (enable) "true" else "false"
        val (codeOk, out) = ShizukuShell.exec("cmd power set-fixed-performance-mode-enabled $flag", timeoutMs = 8_000L)
        val unsupported = out.contains("not supported", ignoreCase = true) ||
            out.contains("unknown", ignoreCase = true) ||
            out.contains("exception", ignoreCase = true)
        val ok = (codeOk && !unsupported)
        if (!enable) {
            isFixedPerfActive = false
            if (codeOk || unsupported) {
                runCatching { Prefs.fixedPerfModified = false }
            }
        } else if (ok) {
            isFixedPerfActive = true
        } else {
            isFixedPerfActive = false
            runCatching { Prefs.fixedPerfModified = false }
        }
        return ok
    }

    fun checkThermalGuard(tempC: Float) {
        val persistedMod = runCatching { Prefs.fixedPerfModified }.getOrDefault(false)
        if (!isFixedPerfActive && !persistedMod) return
        val limit = Prefs.turboThermalLimitC
        if (tempC >= limit) {
            setFixedPerformanceMode(false)
            isThermalCooldown = true
            lastBoostSummary = "Thermal Guard: PerfHAL OFF (${String.format(Locale.US, "%.1f", tempC)}°C)"
        }
    }

    /** Releases orphaned Power HAL locks left behind if the app process died while HUD was not running (#05). */
    fun recoverOrphanedFixedPerf() {
        val persistedMod = runCatching { Prefs.fixedPerfModified }.getOrDefault(false)
        if (!persistedMod) return
        val userKeptToggleOn = runCatching { Prefs.turboFixedPerf }.getOrDefault(false)
        if (!OverlayService.isRunning && !userKeptToggleOn) {
            setFixedPerformanceMode(false)
        } else {
            isFixedPerfActive = true
        }
    }

    fun optimizeGameArtProfile(pkgRaw: String): String {
        val pkg = ShizukuShell.sanitizePackage(pkgRaw)
        if (!ShizukuShell.isReady()) {
            return AppStrings.pick(
                en = "Shizuku is not active or permitted.",
                id = "Shizuku belum aktif atau belum diizinkan.",
                ja = "Shizukuが無効か、許可されていません。",
                es = "Shizuku no está activo o autorizado.",
                pt = "O Shizuku não está ativo ou autorizado."
            )
        }
        if (pkg.isEmpty() || isSystemOrSelfPkg(pkg)) {
            return AppStrings.pick(
                en = "No game detected yet. Launch your game briefly with HUD active first.",
                id = "Belum ada game terdeteksi. Buka game sebentar dengan HUD aktif dulu.",
                ja = "ゲームが未検出です。HUDを有効にした状態で一度ゲームを起動してください。",
                es = "Aún no se detectó juego. Abre el juego brevemente con el HUD activo.",
                pt = "Nenhum jogo detectado. Abra o jogo brevemente com o HUD ativo."
            )
        }
        val (ok, out) = ShizukuShell.exec("cmd package compile -m speed-profile -f '$pkg'", timeoutMs = 90_000L)
        val shortName = pkg.substringAfterLast('.')
        return if (ok && !out.contains("Failure", ignoreCase = true)) {
            AppStrings.pick(
                en = "ART speed-profile OK for $shortName",
                id = "ART speed-profile OK untuk $shortName",
                ja = "$shortName の ART speed-profile 完了",
                es = "ART speed-profile listo para $shortName",
                pt = "ART speed-profile concluído para $shortName"
            )
        } else {
            val fallback = AppStrings.pick(
                en = "unsupported",
                id = "tidak didukung",
                ja = "非対応",
                es = "no compatible",
                pt = "não suportado"
            )
            val detail = out.ifBlank { fallback }.take(60)
            AppStrings.pick(
                en = "ART failed: $detail",
                id = "ART gagal: $detail",
                ja = "ART 失敗: $detail",
                es = "Error ART: $detail",
                pt = "Falha no ART: $detail"
            )
        }
    }

    fun shutdownSafely() {
        val persistedMod = runCatching { Prefs.fixedPerfModified }.getOrDefault(false)
        if (isFixedPerfActive || persistedMod) {
            setFixedPerformanceMode(false)
        }
        isThermalCooldown = false
    }

    fun applyGamePreset(preset: GamePreset): Pair<Boolean, String> {
        if (!ShizukuShell.isReady()) {
            return false to AppStrings.pick(
                en = "Shizuku is not active. Start & grant Shizuku first.",
                id = "Shizuku belum aktif. Jalankan & izinkan Shizuku dulu.",
                ja = "Shizukuが無効です。先に起動して権限を許可してください。",
                es = "Shizuku no está activo. Inícialo y autorízalo primero.",
                pt = "O Shizuku não está ativo. Inicie e autorize primeiro."
            )
        }
        val (ok, out) = ShizukuShell.exec(GameProfileEngine.buildApplyScript(preset), timeoutMs = 15_000L)
        val parts = out.lines().lastOrNull()?.trim()?.split(':').orEmpty()
        val foundCount = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val okCount = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (!ok) {
            return false to AppStrings.pick(
                en = "Failed to apply ${preset.name} preset (check Shizuku permission)",
                id = "Gagal menerapkan preset ${preset.name} (cek izin Shizuku)",
                ja = "${preset.name} プリセットの適用に失敗しました (Shizuku権限を確認)",
                es = "Error al aplicar preset ${preset.name} (revisa permiso de Shizuku)",
                pt = "Falha ao aplicar predefinição ${preset.name} (verifique o Shizuku)"
            )
        }
        if (foundCount <= 0) {
            return false to AppStrings.pick(
                en = "${preset.name} is not installed on this device (use the Games tab for other games)",
                id = "${preset.name} belum terpasang di perangkat ini (gunakan tab Game untuk game lain)",
                ja = "${preset.name} は未インストールです (他のゲームは「ゲーム」タブを使用)",
                es = "${preset.name} no está instalado en este dispositivo (usa la pestaña Juegos)",
                pt = "${preset.name} não está instalado neste dispositivo (use a aba Jogos)"
            )
        }
        if (okCount <= 0) {
            return false to AppStrings.pick(
                en = "Could not apply Game Mode for ${preset.name} on this ROM",
                id = "Gagal menerapkan Game Mode untuk ${preset.name} di ROM ini",
                ja = "このROMでは ${preset.name} のゲームモードを適用できませんでした",
                es = "No se pudo aplicar Game Mode para ${preset.name} en esta ROM",
                pt = "Não foi possível aplicar o Game Mode para ${preset.name} nesta ROM"
            )
        }
        // Only adjust global animation scales after confirming the target game is installed and configured (#06).
        ShizukuPerformanceTweaks.applyFastAnimationScalesPreservingOriginal()
        preset.packages.firstOrNull()?.let { firstPkg ->
            val safe = ShizukuShell.sanitizePackage(firstPkg)
            if (safe.isNotEmpty() && Prefs.lastGamePackage.isBlank()) {
                Prefs.lastGamePackage = safe
            }
        }
        val isNative = preset.downscale == "disable" || preset.downscale == "1.0"
        val scaleSummary = if (isNative) "Native Res" else "${preset.downscale}x"
        lastBoostSummary = "${preset.name} ($scaleSummary • ${preset.targetFps} FPS)"
        val msg = AppStrings.pick(
            en = "${preset.name} preset active ($scaleSummary • Target ${preset.targetFps} FPS)",
            id = "Preset ${preset.name} aktif (${if (isNative) "Resolusi Native" else "Scale ${preset.downscale}x"} • Target ${preset.targetFps} FPS)",
            ja = "${preset.name} プリセット有効 (${if (isNative) "ネイティブ解像度" else "${preset.downscale}x"} • 目標 ${preset.targetFps} FPS)",
            es = "Preset ${preset.name} activo (${if (isNative) "Res. nativa" else "${preset.downscale}x"} • Meta ${preset.targetFps} FPS)",
            pt = "Predefinição ${preset.name} ativa (${if (isNative) "Res. nativa" else "${preset.downscale}x"} • Meta ${preset.targetFps} FPS)"
        )
        return true to msg
    }

    fun resetGamePreset(preset: GamePreset): Pair<Boolean, String> {
        if (!ShizukuShell.isReady()) {
            return false to AppStrings.pick(
                en = "Shizuku is not active.",
                id = "Shizuku belum aktif.",
                ja = "Shizukuが無効です。",
                es = "Shizuku no está activo.",
                pt = "O Shizuku não está ativo."
            )
        }
        val (ok, _) = ShizukuShell.exec(GameProfileEngine.buildResetScript(preset), timeoutMs = 12_000L)
        if (ok && !Prefs.gamingVisualMode && !Prefs.sessionActive) {
            ShizukuPerformanceTweaks.restoreOriginalVisualSettings(includeBlurs = false)
        }
        return if (ok) {
            true to AppStrings.pick(
                en = "${preset.name} settings restored to default",
                id = "Setelan ${preset.name} dikembalikan ke normal",
                ja = "${preset.name} の設定を標準に戻しました",
                es = "Ajustes de ${preset.name} restaurados por defecto",
                pt = "Ajustes de ${preset.name} restaurados ao padrão"
            )
        } else {
            false to AppStrings.pick(
                en = "Failed to reset ${preset.name} preset",
                id = "Gagal mereset preset ${preset.name}",
                ja = "${preset.name} プリセットのリセットに失敗しました",
                es = "Error al restablecer el preset ${preset.name}",
                pt = "Falha ao redefinir a predefinição ${preset.name}"
            )
        }
    }
}
