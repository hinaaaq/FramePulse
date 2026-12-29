package com.shin.framepulse

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.util.Locale

object Prefs {
    private const val PREF_NAME = "framepulse_pro_prefs"
    private const val CRASH_FILE_NAME = "last_crash.log"

    const val LAYOUT_HORIZONTAL = "HORIZONTAL"
    const val LAYOUT_VERTICAL = "VERTICAL"
    const val LAYOUT_MINI = "MINI"

    const val STYLE_GLASS = "GLASS"
    const val STYLE_PILL = "PILL"
    const val STYLE_DECK = "DECK"
    const val STYLE_MINIMAL = "MINIMAL"

    const val FONT_MONO_BOLD = "MONO_BOLD"
    const val FONT_SPORT = "SPORT"
    const val FONT_CLEAN = "CLEAN"
    const val FONT_TECH = "TECH"

    const val THEME_CYBER = "CYBER"
    const val THEME_EMERALD = "EMERALD"
    const val THEME_CRIMSON = "CRIMSON"
    const val THEME_AMBER = "AMBER"
    const val THEME_VIOLET = "VIOLET"

    @Volatile
    private var cachedSp: SharedPreferences? = null

    @Volatile
    private var crashLogFile: File? = null

    fun init(context: Context) {
        if (cachedSp == null || crashLogFile == null) {
            synchronized(this) {
                if (cachedSp == null || crashLogFile == null) {
                    val ctx = context.applicationContext
                    cachedSp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    crashLogFile = File(ctx.filesDir, CRASH_FILE_NAME)
                }
            }
        }
    }

    private fun sp(): SharedPreferences {
        return cachedSp ?: throw IllegalStateException("Prefs.init() must be called first")
    }

    private fun crashFile(): File? = crashLogFile

    var layoutMode: String
        get() = sp().getString("layout_mode", LAYOUT_HORIZONTAL) ?: LAYOUT_HORIZONTAL
        set(v) = sp().edit().putString("layout_mode", v).apply()

    var hudStyle: String
        get() = sp().getString("hud_style", STYLE_GLASS) ?: STYLE_GLASS
        set(v) = sp().edit().putString("hud_style", v).apply()

    var fontStyle: String
        get() = sp().getString("font_style", FONT_SPORT) ?: FONT_SPORT
        set(v) = sp().edit().putString("font_style", v).apply()

    var themeMode: String
        get() = sp().getString("theme_mode", THEME_CYBER) ?: THEME_CYBER
        set(v) = sp().edit().putString("theme_mode", v).apply()

    var showFps: Boolean
        get() = sp().getBoolean("show_fps", true)
        set(v) = sp().edit().putBoolean("show_fps", v).apply()

    var showFrameTime: Boolean
        get() = sp().getBoolean("show_frametime", true)
        set(v) = sp().edit().putBoolean("show_frametime", v).apply()

    var showCpu: Boolean
        get() = sp().getBoolean("show_cpu", true)
        set(v) = sp().edit().putBoolean("show_cpu", v).apply()

    var showClock: Boolean
        get() = sp().getBoolean("show_clock", false)
        set(v) = sp().edit().putBoolean("show_clock", v).apply()

    var showGpu: Boolean
        get() = sp().getBoolean("show_gpu", true)
        set(v) = sp().edit().putBoolean("show_gpu", v).apply()

    var showRam: Boolean
        get() = sp().getBoolean("show_ram", false)
        set(v) = sp().edit().putBoolean("show_ram", v).apply()

    var showTemp: Boolean
        get() = sp().getBoolean("show_temp", true)
        set(v) = sp().edit().putBoolean("show_temp", v).apply()

    var showBatteryPct: Boolean
        get() = sp().getBoolean("show_battery_pct", false)
        set(v) = sp().edit().putBoolean("show_battery_pct", v).apply()

    var showWatt: Boolean
        get() = sp().getBoolean("show_watt", false)
        set(v) = sp().edit().putBoolean("show_watt", v).apply()

    var showNet: Boolean
        get() = sp().getBoolean("show_net", false)
        set(v) = sp().edit().putBoolean("show_net", v).apply()

    var showHudGraph: Boolean
        get() = sp().getBoolean("show_hud_graph", true)
        set(v) = sp().edit().putBoolean("show_hud_graph", v).apply()

    var snapToEdge: Boolean
        get() = sp().getBoolean("snap_to_edge", false)
        set(v) = sp().edit().putBoolean("snap_to_edge", v).apply()

    var graphMaxFps: Int
        get() = sp().getInt("graph_max_fps", 0)
        set(v) = sp().edit().putInt("graph_max_fps", v).apply()

    var bgAlpha: Int
        get() = sp().getInt("bg_alpha", 190)
        set(v) = sp().edit().putInt("bg_alpha", v.coerceIn(0, 255)).apply()

    var textSizeSp: Float
        get() = sp().getFloat("text_size_sp", 10.5f)
        set(v) = sp().edit().putFloat("text_size_sp", v.coerceIn(8f, 16f)).apply()

    var updateIntervalMs: Long
        get() = sp().getLong("update_interval_ms", 500L)
        set(v) = sp().edit().putLong("update_interval_ms", v).apply()

    // Normalized HUD screen fractions (0f..1f) per orientation relative to remaining free space.
    var posFractionXPort: Float
        get() = sp().getFloat("pos_fx_port", 0.04f).coerceIn(0f, 1f)
        set(v) = sp().edit().putFloat("pos_fx_port", v.coerceIn(0f, 1f)).apply()

    var posFractionYPort: Float
        get() = sp().getFloat("pos_fy_port", 0.06f).coerceIn(0f, 1f)
        set(v) = sp().edit().putFloat("pos_fy_port", v.coerceIn(0f, 1f)).apply()

    var posFractionXLand: Float
        get() = sp().getFloat("pos_fx_land", 0.03f).coerceIn(0f, 1f)
        set(v) = sp().edit().putFloat("pos_fx_land", v.coerceIn(0f, 1f)).apply()

    var posFractionYLand: Float
        get() = sp().getFloat("pos_fy_land", 0.04f).coerceIn(0f, 1f)
        set(v) = sp().edit().putFloat("pos_fy_land", v.coerceIn(0f, 1f)).apply()

    fun getPosFractionX(isLandscape: Boolean): Float = if (isLandscape) posFractionXLand else posFractionXPort
    fun getPosFractionY(isLandscape: Boolean): Float = if (isLandscape) posFractionYLand else posFractionYPort

    fun setPosFraction(isLandscape: Boolean, fx: Float, fy: Float) {
        val x = fx.coerceIn(0f, 1f)
        val y = fy.coerceIn(0f, 1f)
        if (isLandscape) {
            sp().edit().putFloat("pos_fx_land", x).putFloat("pos_fy_land", y).apply()
        } else {
            sp().edit().putFloat("pos_fx_port", x).putFloat("pos_fy_port", y).apply()
        }
    }

    /** Resets HUD placement for both orientations and clears legacy pixel coordinates. */
    fun resetHudPosition() {
        sp().edit()
            .remove("pos_fx_port").remove("pos_fy_port")
            .remove("pos_fx_land").remove("pos_fy_land")
            .remove("pos_x").remove("pos_y").remove("pos_x_land").remove("pos_y_land")
            .apply()
    }

    var showQuickButtons: Boolean
        get() = sp().getBoolean("show_quick_buttons", false)
        set(v) = sp().edit().putBoolean("show_quick_buttons", v).apply()

    var lastCrashLog: String
        get() {
            val fileText = runCatching {
                val f = crashFile()
                if (f != null && f.exists()) f.readText(Charsets.UTF_8) else ""
            }.getOrDefault("")
            if (fileText.isNotBlank()) return fileText
            return sp().getString("last_crash_log", "") ?: ""
        }
        set(v) {
            runCatching {
                val f = crashFile()
                if (f != null) {
                    if (v.isBlank()) f.delete() else f.writeText(v, Charsets.UTF_8)
                }
            }
            sp().edit().remove("last_crash_log").apply()
        }

    fun saveCrashLogSync(log: String) {
        runCatching {
            crashFile()?.writeText(log, Charsets.UTF_8)
        }
    }

    var benchmarkHistoryRaw: String
        get() = sp().getString("benchmark_history_raw", "") ?: ""
        set(v) = sp().edit().putString("benchmark_history_raw", v).apply()

    var turboAutoBoost: Boolean
        get() = sp().getBoolean("turbo_auto_boost", false)
        set(v) = sp().edit().putBoolean("turbo_auto_boost", v).apply()

    var turboFixedPerf: Boolean
        get() = sp().getBoolean("turbo_fixed_perf", false)
        set(v) = sp().edit().putBoolean("turbo_fixed_perf", v).apply()

    var turboThermalLimitC: Float
        get() = sp().getFloat("turbo_thermal_limit_c", 43.0f)
        set(v) = sp().edit().putFloat("turbo_thermal_limit_c", v.coerceIn(39f, 46f)).apply()

    var lastGamePackage: String
        get() = sp().getString("last_game_package", "") ?: ""
        set(v) = sp().edit().putString("last_game_package", ShizukuShell.sanitizePackage(v)).apply()

    var appLanguage: String
        get() = sp().getString("app_language", "auto") ?: "auto"
        set(v) = sp().edit().putString("app_language", v).apply()

    var linkedGoogleEmail: String
        get() = sp().getString("linked_google_email", "") ?: ""
        set(v) = sp().edit().putString("linked_google_email", v.trim().lowercase(Locale.US)).apply()

    var hasSeenWelcome: Boolean
        get() = sp().getBoolean("has_seen_welcome", false)
        set(v) = sp().edit().putBoolean("has_seen_welcome", v).apply()

    var skippedUpdateVersion: String
        get() = sp().getString("skipped_update_version", "") ?: ""
        set(v) = sp().edit().putString("skipped_update_version", v).apply()

    var autoShowHudInGames: Boolean
        get() = sp().getBoolean("auto_show_hud_in_games", false)
        set(v) = sp().edit().putBoolean("auto_show_hud_in_games", v).apply()

    var thermalWarningEnabled: Boolean
        get() = sp().getBoolean("thermal_warning_enabled", true)
        set(v) = sp().edit().putBoolean("thermal_warning_enabled", v).apply()

    var gamingVisualMode: Boolean
        get() = sp().getBoolean("gaming_visual_mode", false)
        set(v) = sp().edit().putBoolean("gaming_visual_mode", v).apply()

    var lockedRefreshRateHz: Int
        get() = sp().getInt("locked_refresh_rate_hz", 0)
        set(v) = sp().edit().putInt("locked_refresh_rate_hz", v).apply()

    var hasChosenLanguage: Boolean
        get() = sp().getBoolean("has_chosen_language", false)
        set(v) = sp().edit().putBoolean("has_chosen_language", v).apply()

    var lastSeenVersionName: String
        get() = sp().getString("last_seen_version_name", "") ?: ""
        set(v) = sp().edit().putString("last_seen_version_name", v).apply()

    var showPing: Boolean
        get() = sp().getBoolean("show_ping", false)
        set(v) = sp().edit().putBoolean("show_ping", v).apply()

    /** "AUTO" (restore system default), "CLOUDFLARE" or "GOOGLE". */
    var privateDnsPreset: String
        get() = sp().getString("private_dns_preset", "AUTO") ?: "AUTO"
        set(v) = sp().edit().putString("private_dns_preset", v).apply()

    var netStabilizerOnLaunch: Boolean
        get() = sp().getBoolean("net_stabilizer_on_launch", true)
        set(v) = sp().edit().putBoolean("net_stabilizer_on_launch", v).apply()

    // Persists every system tweak before execution so interrupted sessions can still roll back.
    var netGuardActive: Boolean
        get() = sp().getBoolean("ng_active", false)
        set(v) = sp().edit().putBoolean("ng_active", v).apply()

    var netGuardPrevRestrictBg: Boolean
        get() = sp().getBoolean("ng_prev_restrict_bg", false)
        set(v) = sp().edit().putBoolean("ng_prev_restrict_bg", v).apply()

    /** Comma-separated UIDs that FramePulse itself added to the restrict-background whitelist ("" = none). */
    var netGuardAddedUids: String
        get() = sp().getString("ng_added_uids", "") ?: ""
        set(v) = sp().edit().putString("ng_added_uids", v).apply()

    var wifiScanModified: Boolean
        get() = sp().getBoolean("wifi_scan_modified", false)
        set(v) = sp().edit().putBoolean("wifi_scan_modified", v).apply()

    var wifiScanPrevEnabled: Boolean
        get() = sp().getBoolean("wifi_scan_prev_enabled", true)
        set(v) = sp().edit().putBoolean("wifi_scan_prev_enabled", v).apply()

    var sessionActive: Boolean
        get() = sp().getBoolean("session_active", false)
        set(v) = sp().edit().putBoolean("session_active", v).apply()

    var sessionPackage: String
        get() = sp().getString("session_package", "") ?: ""
        set(v) = sp().edit().putString("session_package", ShizukuShell.sanitizePackage(v)).apply()

    var sessionStartMs: Long
        get() = sp().getLong("session_start_ms", 0L)
        set(v) = sp().edit().putLong("session_start_ms", v).apply()

    /** True when the launcher started the HUD itself so it can stop it again when the game ends. */
    var sessionStartedHud: Boolean
        get() = sp().getBoolean("session_started_hud", false)
        set(v) = sp().edit().putBoolean("session_started_hud", v).apply()

    var sessionAnimModified: Boolean
        get() = sp().getBoolean("session_anim_modified", false)
        set(v) = sp().edit().putBoolean("session_anim_modified", v).apply()

    var sessionPrevAnimScales: String
        get() = sp().getString("session_prev_anim", "") ?: ""
        set(v) = sp().edit().putString("session_prev_anim", v).apply()

    var sessionHzModified: Boolean
        get() = sp().getBoolean("session_hz_modified", false)
        set(v) = sp().edit().putBoolean("session_hz_modified", v).apply()

    var sessionPrevLockedHz: Int
        get() = sp().getInt("session_prev_hz", 0)
        set(v) = sp().edit().putInt("session_prev_hz", v).apply()

    var manualGamePackages: Set<String>
        get() = (sp().getStringSet("manual_game_pkgs", emptySet()) ?: emptySet()).toSet()
        set(v) = sp().edit().putStringSet("manual_game_pkgs", v.toHashSet()).apply()

    fun getGameLaunchMode(pkg: String): String =
        sp().getString("game_mode_" + ShizukuShell.sanitizePackage(pkg), GameLaunchMode.AUTO_BEST.name)
            ?: GameLaunchMode.AUTO_BEST.name

    fun setGameLaunchMode(pkg: String, mode: GameLaunchMode) {
        val safe = ShizukuShell.sanitizePackage(pkg)
        if (safe.isNotEmpty()) sp().edit().putString("game_mode_$safe", mode.name).apply()
    }

    /** Tracks whether startup healing has cleared sticky game downscale overrides. */
    var downscaleHealedVersion: Int
        get() = sp().getInt("downscale_healed_ver", 0)
        set(v) = sp().edit().putInt("downscale_healed_ver", v).apply()

    /** 0 = Liquid Glass, 1 = Slate Dark, 2 = Frosted Light */
    var widgetStyle: Int
        get() = sp().getInt("widget_style", 0).coerceIn(0, 2)
        set(v) = sp().edit().putInt("widget_style", v.coerceIn(0, 2)).apply()

    /**
     * Per-install 256-bit random token (64 hex chars) bound to leaderboard nickname claims so
     * knowing a user's email cannot hijack or rate-limit their leaderboard entry.
     */
    fun getOrCreateLeaderboardClientKey(): String = synchronized(this) {
        val existing = sp().getString("lb_client_key_v2", "") ?: ""
        if (existing.length == 64 && existing.all { it in '0'..'9' || it in 'a'..'f' }) {
            return existing
        }
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        val generated = bytes.joinToString("") { "%02x".format(it) }
        sp().edit().putString("lb_client_key_v2", generated).commit()
        generated
    }

    /** Persisted before enabling Power HAL fixed performance mode so process death never leaves it stuck (#05). */
    var fixedPerfModified: Boolean
        get() = sp().getBoolean("fixed_perf_modified", false)
        set(v) = sp().edit().putBoolean("fixed_perf_modified", v).apply()

    /** Tracks saved pre-tweak global animation scales and window blur preference (#06). */
    var visualOrigSaved: Boolean
        get() = sp().getBoolean("visual_orig_saved", false)
        set(v) = sp().edit().putBoolean("visual_orig_saved", v).apply()

    var origWindowAnimScale: String
        get() = sp().getString("orig_win_anim_scale", "") ?: ""
        set(v) = sp().edit().putString("orig_win_anim_scale", v).apply()

    var origTransitionAnimScale: String
        get() = sp().getString("orig_trans_anim_scale", "") ?: ""
        set(v) = sp().edit().putString("orig_trans_anim_scale", v).apply()

    var origAnimatorDurationScale: String
        get() = sp().getString("orig_animator_dur_scale", "") ?: ""
        set(v) = sp().edit().putString("orig_animator_dur_scale", v).apply()

    var origDisableWindowBlurs: String
        get() = sp().getString("orig_disable_win_blurs", "") ?: ""
        set(v) = sp().edit().putString("orig_disable_win_blurs", v).apply()
}
