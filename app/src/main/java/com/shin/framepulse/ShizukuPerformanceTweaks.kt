package com.shin.framepulse

import android.content.Context

object ShizukuPerformanceTweaks {

    private val heavyBackgroundApps = listOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.shopee.id",
        "com.tokopedia.tkpd",
        "com.google.android.youtube",
        "com.android.chrome"
    )

    fun isShizukuReady(): Boolean = ShizukuShell.isReady()

    fun openShizuku(context: Context): String =
        ShizukuShell.ensureReadyOrPrompt(context) ?: ShizukuShell.openShizukuApp(context, notRunning = false)

    fun applySmartStandbyBucket(excludePkg: String?): String {
        if (!isShizukuReady()) {
            return AppStrings.pick(
                en = "Ensure Shizuku is active & permitted for Smart Standby",
                id = "Pastikan Shizuku aktif & diizinkan untuk Smart Standby",
                ja = "スマート待機を使うにはShizukuを有効化・許可してください",
                es = "Asegúrate de que Shizuku esté activo y autorizado para Smart Standby",
                pt = "Verifique se o Shizuku está ativo e autorizado para o Smart Standby"
            )
        }
        val safeExclude = ShizukuShell.sanitizePackage(excludePkg)
        val targets = heavyBackgroundApps.filter { it != safeExclude }
        val script = buildString {
            append("count=0; ")
            for (pkg in targets) {
                append("if pm path '").append(pkg).append("' >/dev/null 2>&1 && am set-standby-bucket '")
                    .append(pkg).append("' restricted >/dev/null 2>&1; then count=$((count+1)); fi; ")
            }
            append("echo \"\$count\"")
        }
        val (ok, out) = ShizukuShell.exec(script, timeoutMs = 15_000L)
        val affected = out.lines().lastOrNull()?.trim()?.toIntOrNull() ?: 0
        return when {
            ok && affected > 0 -> AppStrings.pick(
                en = "Smart Standby active ($affected background apps restricted)",
                id = "Smart Standby aktif ($affected app latar belakang dibatasi)",
                ja = "スマート待機 有効 (バックグラウンド $affected 件を制限)",
                es = "Smart Standby activo ($affected apps en segundo plano restringidas)",
                pt = "Smart Standby ativo ($affected apps em segundo plano restritos)"
            )
            ok -> AppStrings.pick(
                en = "Smart Standby complete (no listed heavy apps installed)",
                id = "Smart Standby selesai (tidak ada app berat yang terpasang)",
                ja = "スマート待機 完了 (対象アプリ未検出)",
                es = "Smart Standby completado (no hay apps pesadas instaladas)",
                pt = "Smart Standby concluído (nenhum app pesado instalado)"
            )
            else -> AppStrings.pick(
                en = "Ensure Shizuku is active for Smart Standby Bucket",
                id = "Pastikan Shizuku aktif untuk Smart Standby Bucket",
                ja = "スマート待機にはShizukuを有効にしてください",
                es = "Activa Shizuku para Smart Standby Bucket",
                pt = "Ative o Shizuku para o Smart Standby Bucket"
            )
        }
    }

    fun restoreStandbyBuckets(): String {
        if (!isShizukuReady()) {
            return AppStrings.pick(
                en = "Shizuku is not active",
                id = "Shizuku belum aktif",
                ja = "Shizukuが無効です",
                es = "Shizuku no está activo",
                pt = "O Shizuku não está ativo"
            )
        }
        val script = buildString {
            append("count=0; ")
            for (pkg in heavyBackgroundApps) {
                append("if pm path '").append(pkg).append("' >/dev/null 2>&1 && am set-standby-bucket '")
                    .append(pkg).append("' active >/dev/null 2>&1; then count=$((count+1)); fi; ")
            }
            append("echo \"\$count\"")
        }
        val (ok, out) = ShizukuShell.exec(script, timeoutMs = 15_000L)
        val restored = out.lines().lastOrNull()?.trim()?.toIntOrNull() ?: 0
        return if (ok) {
            AppStrings.pick(
                en = "Standby Buckets restored ($restored apps)",
                id = "Standby Bucket dipulihkan ($restored app)",
                ja = "待機バケットを復元しました ($restored 件)",
                es = "Standby Buckets restaurados ($restored apps)",
                pt = "Standby Buckets restaurados ($restored apps)"
            )
        } else {
            AppStrings.pick(
                en = "Failed to restore Standby Buckets (check Shizuku)",
                id = "Gagal memulihkan Standby Bucket (cek Shizuku)",
                ja = "待機バケットの復元に失敗しました (Shizukuを確認)",
                es = "Error al restaurar Standby Buckets (revisa Shizuku)",
                pt = "Falha ao restaurar Standby Buckets (verifique o Shizuku)"
            )
        }
    }

    fun applyRefreshRateLock(hz: Int): String = applyRefreshRateLockResult(hz).second

    fun applyRefreshRateLockResult(hz: Int): Pair<Boolean, String> {
        val safeHz = hz.coerceIn(0, 240)
        val cmd = if (safeHz <= 0) {
            "settings delete system min_refresh_rate >/dev/null 2>&1; settings delete system peak_refresh_rate >/dev/null 2>&1; true"
        } else {
            "settings put system min_refresh_rate $safeHz.0 && settings put system peak_refresh_rate $safeHz.0"
        }
        val (ok, err) = ShizukuShell.exec(cmd)
        return if (ok) {
            Prefs.lockedRefreshRateHz = safeHz
            val msg = if (safeHz <= 0) {
                AppStrings.pick(
                    en = "Refresh Rate reset to Auto",
                    id = "Refresh Rate dikembalikan ke Auto",
                    ja = "リフレッシュレートを自動に戻しました",
                    es = "Tasa de refresco restablecida a Auto",
                    pt = "Taxa de atualização redefinida para Auto"
                )
            } else {
                AppStrings.pick(
                    en = "Refresh Rate locked to ${safeHz}Hz",
                    id = "Refresh Rate dikunci ke ${safeHz}Hz",
                    ja = "リフレッシュレートを ${safeHz}Hz に固定しました",
                    es = "Tasa de refresco fijada en ${safeHz}Hz",
                    pt = "Taxa de atualização fixada em ${safeHz}Hz"
                )
            }
            true to msg
        } else {
            val fallback = AppStrings.pick(
                en = "Check Shizuku permission",
                id = "Cek izin Shizuku",
                ja = "Shizuku権限を確認してください",
                es = "Revisa el permiso de Shizuku",
                pt = "Verifique a permissão do Shizuku"
            )
            val detail = err.ifBlank { fallback }.take(80)
            val msg = AppStrings.pick(
                en = "Failed to set Refresh Rate: $detail",
                id = "Gagal atur Refresh Rate: $detail",
                ja = "リフレッシュレート設定に失敗: $detail",
                es = "Error al ajustar tasa de refresco: $detail",
                pt = "Falha ao definir taxa de atualização: $detail"
            )
            false to msg
        }
    }

    private val safeScaleRegex = Regex("^(null|[0-9]+(\\.[0-9]+)?)$")
    private val safeBlurRegex = Regex("^(null|0|1)$")

    internal fun targetFastScale(savedOriginal: String): String {
        val parsed = savedOriginal.trim().toFloatOrNull()
        return if (parsed != null && parsed <= 0.5f) savedOriginal.trim() else "0.5"
    }

    internal fun buildRestoreSettingCmd(settingKey: String, savedOriginal: String, defaultFallback: String): String {
        val clean = savedOriginal.trim()
        return when {
            clean == "null" -> "settings delete global $settingKey >/dev/null 2>&1; true"
            clean.isNotEmpty() && safeScaleRegex.matches(clean) -> "settings put global $settingKey $clean"
            else -> "settings put global $settingKey $defaultFallback"
        }
    }

    private fun snapshotOriginalVisualSettingsIfNeeded() {
        if (Prefs.visualOrigSaved || !isShizukuReady()) return
        val (ok, out) = ShizukuShell.exec(
            "w=\$(settings get global window_animation_scale); " +
                "t=\$(settings get global transition_animation_scale); " +
                "a=\$(settings get global animator_duration_scale); " +
                "b=\$(settings get global disable_window_blurs); " +
                "printf '%s|%s|%s|%s\\n' \"\$w\" \"\$t\" \"\$a\" \"\$b\"",
            timeoutMs = 6_000L
        )
        if (!ok) return
        val parts = out.lines().lastOrNull()?.trim()?.split('|').orEmpty()
        if (parts.size < 4) return
        val w = parts[0].trim().takeIf { safeScaleRegex.matches(it) } ?: "1.0"
        val t = parts[1].trim().takeIf { safeScaleRegex.matches(it) } ?: "1.0"
        val a = parts[2].trim().takeIf { safeScaleRegex.matches(it) } ?: "1.0"
        val b = parts[3].trim().takeIf { safeBlurRegex.matches(it) } ?: "0"
        Prefs.origWindowAnimScale = w
        Prefs.origTransitionAnimScale = t
        Prefs.origAnimatorDurationScale = a
        Prefs.origDisableWindowBlurs = b
        Prefs.visualOrigSaved = true
    }

    fun applyFastAnimationScalesPreservingOriginal(): Boolean {
        if (!isShizukuReady()) return false
        snapshotOriginalVisualSettingsIfNeeded()
        val wTarget = targetFastScale(Prefs.origWindowAnimScale)
        val tTarget = targetFastScale(Prefs.origTransitionAnimScale)
        val aTarget = targetFastScale(Prefs.origAnimatorDurationScale)
        val cmd = "settings put global window_animation_scale $wTarget && " +
            "settings put global transition_animation_scale $tTarget && " +
            "settings put global animator_duration_scale $aTarget"
        return ShizukuShell.exec(cmd, timeoutMs = 6_000L).first
    }

    fun restoreOriginalVisualSettings(includeBlurs: Boolean): Pair<Boolean, String> {
        val cmds = mutableListOf<String>()
        if (includeBlurs) {
            val origBlur = Prefs.origDisableWindowBlurs.takeIf { Prefs.visualOrigSaved && safeBlurRegex.matches(it) } ?: "0"
            cmds.add(buildRestoreSettingCmd("disable_window_blurs", origBlur, "0"))
        }
        val origW = if (Prefs.visualOrigSaved) Prefs.origWindowAnimScale else "1.0"
        val origT = if (Prefs.visualOrigSaved) Prefs.origTransitionAnimScale else "1.0"
        val origA = if (Prefs.visualOrigSaved) Prefs.origAnimatorDurationScale else "1.0"
        cmds.add(buildRestoreSettingCmd("window_animation_scale", origW, "1.0"))
        cmds.add(buildRestoreSettingCmd("transition_animation_scale", origT, "1.0"))
        cmds.add(buildRestoreSettingCmd("animator_duration_scale", origA, "1.0"))
        val res = ShizukuShell.exec(cmds.joinToString(" && "), timeoutMs = 8_000L)
        if (res.first && includeBlurs) {
            Prefs.visualOrigSaved = false
        }
        return res
    }

    fun setGamingVisualMode(enabled: Boolean): String {
        val (ok, err) = if (enabled) {
            snapshotOriginalVisualSettingsIfNeeded()
            val wTarget = targetFastScale(Prefs.origWindowAnimScale)
            val tTarget = targetFastScale(Prefs.origTransitionAnimScale)
            val aTarget = targetFastScale(Prefs.origAnimatorDurationScale)
            val cmd = "settings put global disable_window_blurs 1 && " +
                "settings put global window_animation_scale $wTarget && " +
                "settings put global transition_animation_scale $tTarget && " +
                "settings put global animator_duration_scale $aTarget"
            ShizukuShell.exec(cmd)
        } else {
            restoreOriginalVisualSettings(includeBlurs = true)
        }
        return if (ok) {
            Prefs.gamingVisualMode = enabled
            if (enabled) {
                AppStrings.pick(
                    en = "Gaming Visual Mode ON (Blur OFF, Fast Anim)",
                    id = "Gaming Visual Mode AKTIF (Blur OFF, Animasi Cepat)",
                    ja = "ゲーミング表示モード ON (ぼかしOFF・高速アニメ)",
                    es = "Modo visual gaming ACTIVO (sin desenfoque, anim. rápida)",
                    pt = "Modo visual gaming ATIVO (sem desfoque, anim. rápida)"
                )
            } else {
                AppStrings.pick(
                    en = "Gaming Visual Mode OFF (Original Settings Restored)",
                    id = "Gaming Visual Mode NONAKTIF (Setelan Asli Dipulihkan)",
                    ja = "ゲーミング表示モード OFF (元の設定を復元)",
                    es = "Modo visual gaming INACTIVO (ajustes originales restaurados)",
                    pt = "Modo visual gaming INATIVO (ajustes originais restaurados)"
                )
            }
        } else {
            val fallback = AppStrings.pick(
                en = "Check Shizuku permission",
                id = "Cek izin Shizuku",
                ja = "Shizuku権限を確認してください",
                es = "Revisa el permiso de Shizuku",
                pt = "Verifique a permissão do Shizuku"
            )
            val detail = err.ifBlank { fallback }.take(80)
            AppStrings.pick(
                en = "Failed to change Visual Mode: $detail",
                id = "Gagal ubah Visual Mode: $detail",
                ja = "表示モード変更に失敗: $detail",
                es = "Error al cambiar modo visual: $detail",
                pt = "Falha ao alterar modo visual: $detail"
            )
        }
    }

    fun runDeepArtCompileAndTrim(targetPkg: String): String {
        if (!isShizukuReady()) {
            return AppStrings.pick(
                en = "Shizuku is not active or permission not granted",
                id = "Shizuku belum aktif atau izin belum diberikan",
                ja = "Shizukuが無効か、権限が許可されていません",
                es = "Shizuku no está activo o sin permiso",
                pt = "O Shizuku não está ativo ou sem permissão"
            )
        }
        val safePkg = ShizukuShell.sanitizePackage(targetPkg)
        if (safePkg.isBlank() || safePkg == "com.shin.framepulse") {
            return AppStrings.pick(
                en = "Open your game once first so its package is detected",
                id = "Buka game dulu sekali agar package terdeteksi",
                ja = "パッケージ検出のため一度ゲームを起動してください",
                es = "Abre tu juego una vez primero para detectar su paquete",
                pt = "Abra o jogo uma vez primeiro para detectar o pacote"
            )
        }
        val (okTrim, _) = ShizukuShell.exec("pm trim-caches 512M", timeoutMs = 15_000L)
        val (okArt, err) = ShizukuShell.exec(
            "cmd package compile -m speed -f '$safePkg'",
            timeoutMs = 90_000L
        )
        return if (okArt && !err.contains("Failure", ignoreCase = true)) {
            val trimNote = if (okTrim) {
                AppStrings.pick(
                    en = " + Cache trimmed",
                    id = " + Cache bersih",
                    ja = " + キャッシュ整理済",
                    es = " + Caché limpiada",
                    pt = " + Cache limpo"
                )
            } else ""
            AppStrings.pick(
                en = "Deep ART (speed) finished for $safePkg$trimNote",
                id = "Deep ART (speed) selesai untuk $safePkg$trimNote",
                ja = "$safePkg の Deep ART (speed) 完了$trimNote",
                es = "Deep ART (speed) completado para $safePkg$trimNote",
                pt = "Deep ART (speed) concluído para $safePkg$trimNote"
            )
        } else {
            val fallback = AppStrings.pick(
                en = "Check Shizuku permission",
                id = "Cek izin Shizuku",
                ja = "Shizuku権限を確認してください",
                es = "Revisa el permiso de Shizuku",
                pt = "Verifique a permissão do Shizuku"
            )
            val detail = err.ifBlank { fallback }.take(80)
            AppStrings.pick(
                en = "Deep ART failed: $detail",
                id = "Deep ART gagal: $detail",
                ja = "Deep ART 失敗: $detail",
                es = "Error en Deep ART: $detail",
                pt = "Falha no Deep ART: $detail"
            )
        }
    }

    private const val CURRENT_DOWNSCALE_HEAL_VERSION = 111

    @Volatile
    private var healingInFlight = false

    private fun collectGameScaleTargets(includeOverlayList: Boolean = true): Set<String> {
        val targets = LinkedHashSet<String>()
        fun addSafe(raw: String?) {
            val clean = ShizukuShell.sanitizePackage(raw)
            if (clean.isNotEmpty() && clean != "com.shin.framepulse") targets.add(clean)
        }
        addSafe(Prefs.lastGamePackage)
        addSafe(Prefs.sessionPackage)
        Prefs.manualGamePackages.forEach { addSafe(it) }
        GameProfileEngine.allKnownGamePackages.forEach { addSafe(it) }
        if (includeOverlayList && isShizukuReady()) {
            val (ok, out) = ShizukuShell.exec("device_config list game_overlay", timeoutMs = 5_000L)
            if (ok) {
                out.lineSequence().forEach { line ->
                    val key = line.substringBefore('=').trim()
                    addSafe(key)
                }
            }
        }
        return targets
    }

    /** Clears sticky game_overlay and downscale overrides so games render at native bounds. */
    fun healLegacyDownscaleOverrides() {
        if (Prefs.downscaleHealedVersion >= CURRENT_DOWNSCALE_HEAL_VERSION) return
        if (!isShizukuReady() || healingInFlight) return
        healingInFlight = true
        try {
            val activePkg = if (Prefs.sessionActive) ShizukuShell.sanitizePackage(Prefs.sessionPackage) else ""
            val targets = collectGameScaleTargets(includeOverlayList = true)
            val script = buildString {
                for (pkg in targets) {
                    append("if pm path '$pkg' >/dev/null 2>&1; then ")
                    append("device_config delete game_overlay '$pkg' >/dev/null 2>&1; ")
                    if (pkg == activePkg) {
                        append("cmd game set --mode 2 --downscale disable '$pkg' >/dev/null 2>&1; ")
                    } else {
                        append("cmd game set --mode 1 --downscale disable '$pkg' >/dev/null 2>&1; ")
                    }
                    append("fi; ")
                }
                append("true")
            }
            val (ok, _) = ShizukuShell.exec(script, timeoutMs = 15_000L)
            if (ok) {
                Prefs.downscaleHealedVersion = CURRENT_DOWNSCALE_HEAL_VERSION
            }
        } finally {
            healingInFlight = false
        }
    }

    /** Restores standby buckets, auto refresh rate, visual effects, Power HAL, network settings, and game scale. */
    fun resetAllTweaks(): String {
        if (!isShizukuReady()) {
            return AppStrings.pick(
                en = "Shizuku is not active",
                id = "Shizuku belum aktif",
                ja = "Shizukuが無効です",
                es = "Shizuku no está activo",
                pt = "O Shizuku não está ativo"
            )
        }
        NetworkStabilizer.manualOn = false
        Prefs.turboFixedPerf = false
        runCatching { GameLauncher.restoreAll() }
        runCatching { NetworkStabilizer.deactivate() }
        runCatching { GameBooster.setFixedPerformanceMode(false) }
        runCatching { GameBooster.shutdownSafely() }
        restoreStandbyBuckets()
        applyRefreshRateLock(0)
        setGamingVisualMode(false)
        val targets = collectGameScaleTargets(includeOverlayList = true)
        val resetScript = buildString {
            for (pkg in targets) {
                append("if pm path '$pkg' >/dev/null 2>&1; then ")
                append("device_config delete game_overlay '$pkg' >/dev/null 2>&1; ")
                append("cmd game mode standard '$pkg' >/dev/null 2>&1; ")
                append("cmd game set --mode 1 --downscale disable '$pkg' >/dev/null 2>&1; ")
                append("fi; ")
            }
            append("true")
        }
        if (ShizukuShell.exec(resetScript, timeoutMs = 15_000L).first) {
            Prefs.downscaleHealedVersion = CURRENT_DOWNSCALE_HEAL_VERSION
        }
        return AppStrings.pick(
            en = "All tweaks restored (Standby Active, Auto Hz, Original Visuals, Power HAL, Network & Game Scale)",
            id = "Semua tweak dipulihkan (Standby Active, Hz Auto, Visual, Power HAL, Jaringan & Skala Game Normal)",
            ja = "すべての調整を復元しました (待機標準・自動Hz・元の表示設定・Power HAL・通信・ネイティブ解像度)",
            es = "Todos los ajustes restaurados (Standby activo, Hz Auto, visuales, Power HAL, red y escala)",
            pt = "Todos os ajustes restaurados (Standby ativo, Hz Auto, visuais, Power HAL, rede e escala)"
        )
    }
}
