package com.shin.framepulse

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings
import android.view.Display
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class GameLaunchMode { AUTO_BEST, MAX_PERFORMANCE, BALANCED }

@Immutable
data class InstalledGame(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isManual: Boolean,
    val presetName: String?
)

data class LaunchReport(
    val launchIntent: Intent?,
    val shizukuApplied: Boolean,
    val network: NetworkStabilizer.StabilizerResult?,
    val hudStarted: Boolean,
    val lockedHz: Int
)

/**
 * Built-in game launcher: scans installed games and performs the 1-tap
 * "apply best settings → network stabilizer → HUD → launch game" sequence.
 * Every temporary tweak is recorded in [Prefs] and undone by [restoreAll].
 */
object GameLauncher {

    private val animRegex = Regex("^(null|[0-9]+(\\.[0-9]+)?)$")

    fun presetFor(pkg: String): GamePreset? =
        GameProfileEngine.presets.firstOrNull { pkg in it.packages }

    // ------------------------------------------------------------------ scanning

    private fun launchableApps(context: Context): List<ApplicationInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved.mapNotNull { it.activityInfo?.applicationInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
    }

    @Suppress("DEPRECATION")
    private fun isGameApp(ai: ApplicationInfo): Boolean {
        val legacyFlag = (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        val category = ai.category == ApplicationInfo.CATEGORY_GAME
        return legacyFlag || category || ai.packageName in GameProfileEngine.allKnownGamePackages
    }

    private fun toInstalledGame(context: Context, ai: ApplicationInfo, manual: Boolean): InstalledGame {
        val pm = context.packageManager
        val label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(ai.packageName)
        val icon = runCatching { pm.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        return InstalledGame(ai.packageName, label, icon, manual, presetFor(ai.packageName)?.name)
    }

    /** Auto-detected games + manually added ones, sorted by name. Runs on Dispatchers.IO. */
    suspend fun scanGames(context: Context): List<InstalledGame> = withContext(Dispatchers.IO) {
        val manual = Prefs.manualGamePackages
        launchableApps(context)
            .filter { isGameApp(it) || it.packageName in manual }
            .map { toInstalledGame(context, it, manual = !isGameApp(it)) }
            .sortedBy { it.label.lowercase() }
    }

    /** Launchable apps that are not (yet) in the game list — for "+ Add Game Manually". */
    suspend fun scanAddableApps(context: Context): List<InstalledGame> = withContext(Dispatchers.IO) {
        val manual = Prefs.manualGamePackages
        launchableApps(context)
            .filter { !isGameApp(it) && it.packageName !in manual }
            .map { toInstalledGame(context, it, manual = true) }
            .sortedBy { it.label.lowercase() }
    }

    fun addManualGame(pkg: String) {
        val safe = ShizukuShell.sanitizePackage(pkg)
        if (safe.isNotEmpty()) Prefs.manualGamePackages = Prefs.manualGamePackages + safe
    }

    fun removeManualGame(pkg: String) {
        Prefs.manualGamePackages = Prefs.manualGamePackages - pkg
    }

    // ------------------------------------------------------------------ display capability

    fun supportedRefreshRates(context: Context): List<Int> = runCatching {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val d = dm.getDisplay(Display.DEFAULT_DISPLAY) ?: return@runCatching emptyList()
        d.supportedModes.map { it.refreshRate.roundToInt() }.filter { it >= 24 }.distinct().sorted()
    }.getOrDefault(emptyList())

    /** Picks the refresh rate to lock for [mode]; 0 = leave on Auto. */
    private fun chooseHz(context: Context, mode: GameLaunchMode, preset: GamePreset?): Int {
        val rates = supportedRefreshRates(context)
        if (rates.isEmpty()) return 0
        return when (mode) {
            GameLaunchMode.BALANCED -> 0
            GameLaunchMode.MAX_PERFORMANCE -> rates.max()
            GameLaunchMode.AUTO_BEST -> {
                val target = preset?.targetFps ?: rates.max()
                rates.firstOrNull { it >= target } ?: rates.max()
            }
        }
    }

    // ------------------------------------------------------------------ launch sequence

    /**
     * Steps 1-3 of the launch sequence (blocking shell work, call from Dispatchers.IO).
     * The caller starts [LaunchReport.launchIntent] on the main thread afterwards.
     */
    suspend fun prepareLaunch(context: Context, pkgRaw: String, mode: GameLaunchMode): LaunchReport =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val pkg = ShizukuShell.sanitizePackage(pkgRaw)
            val intent = if (pkg.isEmpty()) null else app.packageManager.getLaunchIntentForPackage(pkg)
            if (pkg.isEmpty() || intent == null) {
                return@withContext LaunchReport(null, false, null, false, 0)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            // A previous session on another game must be rolled back first.
            if (Prefs.sessionActive || (!NetworkStabilizer.manualOn && NetworkStabilizer.hasPendingRestore)) restoreAll()

            Prefs.sessionPackage = pkg
            Prefs.sessionStartMs = System.currentTimeMillis()
            Prefs.sessionStartedHud = !OverlayService.isRunning
            Prefs.sessionActive = true
            Prefs.lastGamePackage = pkg

            val preset = presetFor(pkg)
            var shizukuApplied = false
            var lockedHz = 0

            // 1) Best settings for profile + device
            if (ShizukuShell.isReady()) {
                shizukuApplied = applyShizukuProfile(pkg, mode, preset)
                lockedHz = chooseHz(app, mode, preset)
                if (lockedHz > 0) {
                    Prefs.sessionPrevLockedHz = Prefs.lockedRefreshRateHz
                    Prefs.sessionHzModified = true
                    ShizukuPerformanceTweaks.applyRefreshRateLock(lockedHz)
                }
            }

            // 2) Network Stabilizer
            val net = if (Prefs.netStabilizerOnLaunch) NetworkStabilizer.activate(app, pkg) else null

            // 3) HUD overlay
            var hud = false
            if (Settings.canDrawOverlays(app)) {
                hud = runCatching {
                    ContextCompat.startForegroundService(
                        app,
                        Intent(app, OverlayService::class.java).apply { action = OverlayService.ACTION_START }
                    )
                    true
                }.getOrDefault(false)
            }
            if (!hud) Prefs.sessionStartedHud = false

            LaunchReport(intent, shizukuApplied, net, hud, lockedHz)
        }

    private fun applyShizukuProfile(pkg: String, mode: GameLaunchMode, preset: GamePreset?): Boolean {
        // animator_duration_scale 0.5 (record previous value first; 0.5 not 0 so animators never freeze)
        if (!Prefs.sessionAnimModified) {
            val (_, raw) = ShizukuShell.exec("settings get global animator_duration_scale", 5_000L)
            val prev = raw.trim().takeIf { animRegex.matches(it) } ?: "null"
            Prefs.sessionPrevAnimScales = prev
            Prefs.sessionAnimModified = true
        }
        ShizukuShell.exec("settings put global animator_duration_scale 0.5", 5_000L)

        val modeName = when (mode) {
            GameLaunchMode.BALANCED -> "standard"
            GameLaunchMode.MAX_PERFORMANCE -> "performance"
            GameLaunchMode.AUTO_BEST -> if (preset?.gameMode == "battery") "battery" else "performance"
        }
        // Always clear any stuck downscale override so One UI / Android 14-16 games never crop or zoom
        ShizukuShell.exec("device_config delete game_overlay '$pkg' >/dev/null 2>&1; true", 5_000L)
        var ok = ShizukuShell.exec("cmd game mode $modeName '$pkg'", 8_000L).first

        if (mode == GameLaunchMode.AUTO_BEST && preset != null && modeName == "performance") {
            val fps = preset.targetFps.coerceIn(30, 144)
            ok = ShizukuShell.exec("cmd game set --mode 2 --downscale disable --fps $fps '$pkg'", 8_000L).first || ok
        } else {
            val modeNum = when (modeName) {
                "performance" -> 2
                "battery" -> 3
                else -> 1
            }
            ShizukuShell.exec("cmd game set --mode $modeNum --downscale disable '$pkg'", 6_000L)
        }
        return ok
    }

    // ------------------------------------------------------------------ restore

    /** True while a launcher session (or any FramePulse system tweak) still needs restoring. */
    val hasPendingRestore: Boolean
        get() = Prefs.sessionActive || NetworkStabilizer.hasPendingRestore

    /**
     * Restores every temporary tweak: restrict-background, Wi-Fi scan, WifiLock (unless manualOn),
     * animator_duration_scale and the session refresh-rate lock. Blocking; idempotent.
     * Returns true when nothing is left pending.
     */
    fun restoreAll(): Boolean {
        var complete = if (NetworkStabilizer.manualOn) true else NetworkStabilizer.deactivate()

        if (Prefs.sessionAnimModified) {
            if (ShizukuShell.isReady()) {
                val prev = Prefs.sessionPrevAnimScales
                val cmd = if (prev.isBlank() || prev == "null" || !animRegex.matches(prev)) {
                    "settings delete global animator_duration_scale"
                } else {
                    "settings put global animator_duration_scale $prev"
                }
                if (ShizukuShell.exec(cmd, 5_000L).first) Prefs.sessionAnimModified = false else complete = false
            } else complete = false
        }

        if (Prefs.sessionHzModified) {
            if (ShizukuShell.isReady()) {
                val (hzOk, _) = ShizukuPerformanceTweaks.applyRefreshRateLockResult(Prefs.sessionPrevLockedHz)
                if (hzOk) Prefs.sessionHzModified = false else complete = false
            } else complete = false
        }

        if (complete) {
            Prefs.sessionActive = false
            Prefs.sessionPackage = ""
        }
        return complete
    }

    /**
     * Safety net for sessions orphaned by process death / missed exit detection.
     * Does nothing while the HUD service is alive (it owns the session) or a manual
     * Network Stabilizer toggle is on.
     */
    fun recoverIfOrphaned() {
        if (!hasPendingRestore) return
        if (OverlayService.isRunning || NetworkStabilizer.manualOn) return
        if (Prefs.sessionActive && System.currentTimeMillis() - Prefs.sessionStartMs < 20_000L) return
        restoreAll()
    }
}
