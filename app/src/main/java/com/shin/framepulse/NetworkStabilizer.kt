package com.shin.framepulse

import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

/** Private DNS presets supported by [NetworkStabilizer.applyPrivateDnsPreset]. */
enum class PrivateDnsPreset(val mode: String, val hostname: String?) {
    AUTO("opportunistic", null),
    CLOUDFLARE("hostname", "1dot1dot1dot1.cloudflare-dns.com"),
    GOOGLE("hostname", "dns.google");

    companion object {
        fun fromName(name: String): PrivateDnsPreset =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

/**
 * Network Stabilizer — honest, no-gimmick latency helper.
 *
 * What it really does:
 *  - Holds a Wi-Fi low-latency lock (Android API, no Shizuku) so the radio does not power-save.
 *  - Disables background Wi-Fi scanning (Shizuku) which causes periodic latency spikes.
 *  - Enables Data Saver style "restrict background" (Shizuku) with the game whitelisted, so other
 *    apps can't steal bandwidth in the background (works on Wi-Fi and 4G/5G).
 *  - Optional Private DNS preset (Shizuku).
 *
 * What it does NOT do: it can't change your ISP's routing or make a weak signal stronger.
 *
 * Every change is recorded in [Prefs] BEFORE it is made, so [recoverIfNeeded] can restore the
 * original system state even if the app or service was killed mid-session.
 */
object NetworkStabilizer {

    private val stateLock = Any()
    private val wifiLockGuard = Any()
    private var wifiLock: WifiManager.WifiLock? = null

    private const val MIN_APP_UID = 10_000

    /** True while the user has manually switched the stabilizer on from the Games tab. */
    @Volatile var manualOn: Boolean = false

    // ---------------------------------------------------------------- Wi-Fi low latency lock

    fun acquireWifiLowLatency(context: Context): Boolean = synchronized(wifiLockGuard) {
        runCatching {
            val existing = wifiLock
            if (existing != null && existing.isHeld) return@runCatching true
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                ?: return@runCatching false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            val lock = wm.createWifiLock(mode, "FramePulse:LowLatency")
            lock.setReferenceCounted(false)
            lock.acquire()
            wifiLock = lock
            true
        }.getOrDefault(false)
    }

    fun releaseWifiLowLatency() = synchronized(wifiLockGuard) {
        runCatching { wifiLock?.takeIf { it.isHeld }?.release() }
        wifiLock = null
    }

    fun isWifiLockHeld(): Boolean = synchronized(wifiLockGuard) { wifiLock?.isHeld == true }

    // ---------------------------------------------------------------- Activation / restore

    data class StabilizerResult(
        val wifiLock: Boolean,
        val wifiScanOff: Boolean,
        val bgGuard: Boolean,
        val shizuku: Boolean
    ) {
        val anyActive: Boolean get() = wifiLock || wifiScanOff || bgGuard
    }

    /** Blocking — call from Dispatchers.IO. [gamePackage] is whitelisted from the background data guard. */
    fun activate(context: Context, gamePackage: String?): StabilizerResult = synchronized(stateLock) {
        val app = context.applicationContext
        val lockOk = acquireWifiLowLatency(app)
        if (!ShizukuShell.isReady()) {
            return StabilizerResult(lockOk, wifiScanOff = false, bgGuard = false, shizuku = false)
        }
        val scanOff = disableWifiScan()
        val guard = enableBackgroundGuard(app, gamePackage)
        return StabilizerResult(lockOk, scanOff, guard, shizuku = true)
    }

    /** Blocking — restores everything this object changed. Safe to call repeatedly. */
    fun deactivate(): Boolean = synchronized(stateLock) {
        releaseWifiLowLatency()
        if (!Prefs.wifiScanModified && !Prefs.netGuardActive) return true
        if (!ShizukuShell.isReady()) return false
        val a = restoreWifiScan()
        val b = restoreBackgroundGuard()
        a && b
    }

    /** Call on app / service start: restores leftovers from a session that died unexpectedly. */
    fun recoverIfNeeded(): Boolean {
        if (!Prefs.wifiScanModified && !Prefs.netGuardActive) {
            releaseWifiLowLatency()
            return true
        }
        return deactivate()
    }

    val hasPendingRestore: Boolean get() = Prefs.wifiScanModified || Prefs.netGuardActive

    // ---------------------------------------------------------------- Wi-Fi scan

    private fun disableWifiScan(): Boolean {
        if (Prefs.wifiScanModified) return true
        val (_, raw) = ShizukuShell.exec("settings get global wifi_scan_always_enabled", 5_000L)
        val wasEnabled = raw.trim() == "1"
        if (!wasEnabled) return true // already off: nothing to change, nothing to restore
        Prefs.wifiScanPrevEnabled = true
        Prefs.wifiScanModified = true // persisted BEFORE modifying
        val (ok, _) = ShizukuShell.exec("cmd wifi set-scan-always-available disabled", 8_000L)
        if (!ok) {
            val (ok2, _) = ShizukuShell.exec("settings put global wifi_scan_always_enabled 0", 5_000L)
            if (!ok2) {
                Prefs.wifiScanModified = false
                return false
            }
        }
        return true
    }

    private fun restoreWifiScan(): Boolean {
        if (!Prefs.wifiScanModified) return true
        val (ok, _) = if (Prefs.wifiScanPrevEnabled) {
            ShizukuShell.exec("cmd wifi set-scan-always-available enabled", 8_000L)
        } else true to ""
        val done = ok || ShizukuShell.exec("settings put global wifi_scan_always_enabled 1", 5_000L).first
        if (done) Prefs.wifiScanModified = false
        return done
    }

    // ---------------------------------------------------------------- Background data guard

    private fun uidOf(context: Context, pkgRaw: String?): Int {
        val pkg = ShizukuShell.sanitizePackage(pkgRaw)
        if (pkg.isEmpty()) return -1
        return runCatching {
            @Suppress("DEPRECATION")
            val uid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L)).uid
            } else {
                context.packageManager.getApplicationInfo(pkg, 0).uid
            }
            // uid is an Int resolved by PackageManager — never user text — so it is safe in a command.
            if (uid >= MIN_APP_UID) uid else -1
        }.getOrDefault(-1)
    }

    private fun readRestrictBackground(): Boolean? {
        val (ok, out) = ShizukuShell.exec("cmd netpolicy get restrict-background", 6_000L)
        if (!ok) return null
        val t = out.lowercase()
        return when {
            "disabled" in t || "false" in t -> false
            "enabled" in t || "true" in t -> true
            else -> null
        }
    }

    private fun readWhitelist(): Set<Int>? {
        val (ok, out) = ShizukuShell.exec("cmd netpolicy list restrict-background-whitelist", 6_000L)
        if (!ok) return null
        val tail = out.substringAfter(':', out)
        return Regex("\\d+").findAll(tail).mapNotNull { it.value.toIntOrNull() }.toSet()
    }

    private fun enableBackgroundGuard(context: Context, gamePackage: String?): Boolean {
        if (Prefs.netGuardActive) {
            val gameUid = uidOf(context, gamePackage)
            if (gameUid >= MIN_APP_UID) {
                val currentAdded = Prefs.netGuardAddedUids.split(',')
                    .mapNotNull { it.trim().toIntOrNull() }
                    .toMutableSet()
                val whitelist = readWhitelist() ?: emptySet()
                if (gameUid !in whitelist) {
                    if (ShizukuShell.exec("cmd netpolicy add restrict-background-whitelist $gameUid", 6_000L).first) {
                        currentAdded.add(gameUid)
                        Prefs.netGuardAddedUids = currentAdded.joinToString(",")
                    }
                }
            }
            return true
        }
        val prev = readRestrictBackground() ?: return false
        val whitelist = readWhitelist() ?: emptySet()
        val wanted = listOf(uidOf(context, gamePackage), context.applicationInfo.uid)
            .filter { it >= MIN_APP_UID }
            .distinct()
        val toAdd = wanted.filter { it !in whitelist }

        // Persist BEFORE touching the system so a crash mid-way can still be rolled back.
        Prefs.netGuardPrevRestrictBg = prev
        Prefs.netGuardAddedUids = toAdd.joinToString(",")
        Prefs.netGuardActive = true

        var ok = true
        for (uid in toAdd) {
            ok = ShizukuShell.exec("cmd netpolicy add restrict-background-whitelist $uid", 6_000L).first && ok
        }
        if (!prev) {
            ok = ShizukuShell.exec("cmd netpolicy set restrict-background true", 6_000L).first && ok
        }
        if (!ok) restoreBackgroundGuard()
        return ok
    }

    private fun restoreBackgroundGuard(): Boolean {
        if (!Prefs.netGuardActive) return true
        var ok = true
        if (!Prefs.netGuardPrevRestrictBg) {
            ok = ShizukuShell.exec("cmd netpolicy set restrict-background false", 6_000L).first
        }
        Prefs.netGuardAddedUids.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it >= MIN_APP_UID }
            .forEach { uid ->
                ShizukuShell.exec("cmd netpolicy remove restrict-background-whitelist $uid", 6_000L)
            }
        if (ok) {
            Prefs.netGuardActive = false
            Prefs.netGuardAddedUids = ""
        }
        return ok
    }

    // ---------------------------------------------------------------- Private DNS

    data class DnsState(val mode: String, val hostname: String)

    fun readPrivateDns(): DnsState? {
        if (!ShizukuShell.isReady()) return null
        val (ok, mode) = ShizukuShell.exec("settings get global private_dns_mode", 5_000L)
        if (!ok) return null
        val (_, host) = ShizukuShell.exec("settings get global private_dns_specifier", 5_000L)
        return DnsState(
            mode = mode.trim().ifBlank { "null" },
            hostname = host.trim().let { if (it == "null") "" else it }
        )
    }

    /** Only allow-listed constants ever reach the shell. Returns true on success. */
    fun applyPrivateDnsPreset(preset: PrivateDnsPreset): Boolean {
        if (!ShizukuShell.isReady()) return false
        val ok = when (preset) {
            PrivateDnsPreset.AUTO ->
                ShizukuShell.exec(
                    "settings put global private_dns_mode opportunistic; settings delete global private_dns_specifier; true",
                    8_000L
                ).first
            else -> {
                val host = preset.hostname ?: return false
                ShizukuShell.exec(
                    "settings put global private_dns_specifier $host && settings put global private_dns_mode hostname",
                    8_000L
                ).first
            }
        }
        if (ok) Prefs.privateDnsPreset = preset.name
        return ok
    }
}

/**
 * Lightweight live ping + jitter probe. TCP handshake timing to 1.1.1.1:443 (fallback 8.8.8.8:443)
 * every ~2.5 s on Dispatchers.IO. TCP is used instead of ICMP because many mobile carriers block ICMP.
 * The probe is demand-driven: it stops by itself ~12 s after the last [request].
 */
object PingProbe {
    private val HOSTS = listOf("1.1.1.1", "8.8.8.8")
    private const val PORT = 443
    private const val TIMEOUT_MS = 1_200
    private const val INTERVAL_MS = 2_500L
    private const val IDLE_STOP_MS = 12_000L
    private const val WINDOW = 10

    @Volatile var pingMs: Int = -1
        private set

    @Volatile var jitterMs: Int = -1
        private set

    @Volatile private var lastRequestMs = 0L
    private var job: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val samples = ArrayDeque<Int>()

    /** Cheap to call on every telemetry tick. */
    fun request() {
        lastRequestMs = SystemClock.elapsedRealtime()
        synchronized(this) {
            if (job?.isActive == true) return
            job = scope.launch { loop() }
        }
    }

    private suspend fun loop() {
        while (scope.isActive) {
            while (scope.isActive && SystemClock.elapsedRealtime() - lastRequestMs < IDLE_STOP_MS) {
                record(measureOnce())
                delay(INTERVAL_MS)
            }
            val shouldStop = synchronized(this) {
                if (SystemClock.elapsedRealtime() - lastRequestMs < IDLE_STOP_MS && scope.isActive) {
                    false
                } else {
                    samples.clear()
                    pingMs = -1
                    jitterMs = -1
                    job = null
                    true
                }
            }
            if (shouldStop) break
        }
    }

    private fun measureOnce(): Int {
        for (host in HOSTS) {
            val rtt = runCatching {
                Socket().use { s ->
                    val t0 = System.nanoTime()
                    s.connect(InetSocketAddress(host, PORT), TIMEOUT_MS)
                    ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
                }
            }.getOrNull()
            if (rtt != null) return rtt
        }
        return -1
    }

    private fun record(rtt: Int) = synchronized(this) {
        if (rtt < 0) {
            samples.clear()
            pingMs = -1
            jitterMs = -1
            return@synchronized
        }
        samples.addLast(rtt)
        while (samples.size > WINDOW) samples.removeFirst()
        pingMs = rtt
        jitterMs = if (samples.size >= 2) {
            val list = samples.toList()
            var sum = 0
            for (i in 1 until list.size) sum += abs(list[i] - list[i - 1])
            (sum.toFloat() / (list.size - 1)).toInt()
        } else 0
    }
}
