package com.shin.framepulse

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Entry point used by the "Games" tab in [FramePulseProApp]. */
fun LazyListScope.gamesTabItems(
    isId: Boolean,
    accent: Color,
    shizukuReady: Boolean,
    overlayGranted: Boolean,
    onRequestNotif: () -> Unit,
    onSessionChanged: () -> Unit
) {
    item {
        GamesTabContent(isId, accent, shizukuReady, overlayGranted, onRequestNotif, onSessionChanged)
    }
}

@Composable
private fun GamesTabContent(
    isId: Boolean,
    accent: Color,
    shizukuReady: Boolean,
    overlayGranted: Boolean,
    onRequestNotif: () -> Unit,
    onSessionChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var games by remember { mutableStateOf<List<InstalledGame>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var showPresets by remember { mutableStateOf(false) }
    var launchingPkg by remember { mutableStateOf<String?>(null) }
    var sessionActive by remember { mutableStateOf(Prefs.sessionActive) }
    var sessionPkg by remember { mutableStateOf(Prefs.sessionPackage) }
    var stabilizerOn by remember { mutableStateOf(NetworkStabilizer.manualOn) }
    var wifiLockHeld by remember { mutableStateOf(NetworkStabilizer.isWifiLockHeld()) }
    var autoNetOnLaunch by remember { mutableStateOf(Prefs.netStabilizerOnLaunch) }
    var dnsPreset by remember { mutableStateOf(PrivateDnsPreset.fromName(Prefs.privateDnsPreset)) }
    var dnsInfo by remember { mutableStateOf<String?>(null) }
    var busyNet by remember { mutableStateOf(false) }

    LaunchedEffect(reloadKey) {
        loading = true
        games = GameLauncher.scanGames(context)
        loading = false
    }
    LaunchedEffect(Unit) {
        while (true) {
            sessionActive = Prefs.sessionActive
            sessionPkg = Prefs.sessionPackage
            wifiLockHeld = NetworkStabilizer.isWifiLockHeld()
            stabilizerOn = NetworkStabilizer.manualOn
            delay(1_000L)
        }
    }

    fun toast(id: String, en: String) =
        Toast.makeText(context, if (isId) id else en, Toast.LENGTH_LONG).show()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // ---------------------------------------------------------------- Active session banner
        if (sessionActive) {
            CyberCard(borderColor = EmeraldNeon.copy(alpha = 0.55f), accentGlow = EmeraldNeon) {
                SectionTitle(
                    if (isId) "SESI GAME AKTIF" else "GAME SESSION ACTIVE",
                    sessionPkg.substringAfterLast('.').uppercase(),
                    EmeraldNeon
                )
                Text(
                    if (isId) "Tweak sementara dipulihkan otomatis saat kamu keluar dari game. Bisa juga dipulihkan manual sekarang."
                    else "Temporary tweaks are restored automatically when you leave the game. You can also restore them now.",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val done = withContext(Dispatchers.IO) { GameLauncher.restoreAll(context) }
                            sessionActive = Prefs.sessionActive
                            onSessionChanged()
                            if (done) toast("Semua tweak dipulihkan", "All tweaks restored")
                            else toast("Sebagian belum pulih — aktifkan Shizuku lalu coba lagi", "Some tweaks pending — enable Shizuku and retry")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        if (isId) "Akhiri Sesi & Pulihkan" else "End Session & Restore",
                        color = EmeraldNeon,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // ---------------------------------------------------------------- Network Stabilizer
        CyberCard(borderColor = CyberCyan.copy(alpha = 0.4f), accentGlow = CyberCyan) {
            SectionTitle(
                "NETWORK STABILIZER",
                if (stabilizerOn || sessionActive) (if (isId) "AKTIF" else "ACTIVE") else (if (isId) "SIAGA" else "IDLE"),
                if (stabilizerOn || sessionActive) EmeraldNeon else CyberCyan
            )
            Text(
                if (isId) {
                    "Mengurangi lonjakan ping & jitter dengan mengunci Wi-Fi Low-Latency, mematikan scan Wi-Fi latar belakang, dan membatasi data latar belakang aplikasi lain (Wi-Fi & 4G/5G). " +
                        "Ini TIDAK mengubah rute dasar ISP dan tidak menguatkan sinyal yang lemah."
                } else {
                    "Reduces ping spikes & jitter by locking Wi-Fi Low-Latency, turning off background Wi-Fi scans, and blocking other apps' background data (Wi-Fi & 4G/5G). " +
                        "It does NOT change your ISP's base routing or boost a weak signal."
                },
                color = TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusDotPill("Wi-Fi Lock", if (wifiLockHeld) EmeraldNeon else TextSecondary)
                StatusDotPill("BG Guard", if (Prefs.netGuardActive) EmeraldNeon else TextSecondary)
                StatusDotPill("Scan OFF", if (Prefs.wifiScanModified) EmeraldNeon else TextSecondary)
            }
            if (!shizukuReady) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isId) "Shizuku belum aktif: hanya Wi-Fi Low-Latency Lock yang bisa dipakai."
                    else "Shizuku is off: only the Wi-Fi Low-Latency Lock is available.",
                    color = AmberVolt,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (busyNet) return@Button
                    busyNet = true
                    scope.launch {
                        val turnOn = !stabilizerOn
                        withContext(Dispatchers.IO) {
                            if (turnOn) {
                                NetworkStabilizer.manualOn = true
                                NetworkStabilizer.activate(context, Prefs.lastGamePackage.ifBlank { null })
                            } else {
                                NetworkStabilizer.deactivate()
                                NetworkStabilizer.manualOn = false
                            }
                        }
                        stabilizerOn = NetworkStabilizer.manualOn
                        wifiLockHeld = NetworkStabilizer.isWifiLockHeld()
                        busyNet = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (stabilizerOn) CardSurfaceHigh else CyberCyan)
            ) {
                Text(
                    if (stabilizerOn) (if (isId) "Matikan & Pulihkan" else "Turn Off & Restore")
                    else (if (isId) "Aktifkan Sekarang" else "Activate Now"),
                    color = if (stabilizerOn) TextPrimary else Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            ToggleRow(
                if (isId) "Aktifkan otomatis saat Launch game" else "Auto-enable when launching a game",
                autoNetOnLaunch,
                accent
            ) {
                autoNetOnLaunch = it
                Prefs.netStabilizerOnLaunch = it
            }

            Spacer(Modifier.height(8.dp))
            Text(
                if (isId) "Private DNS (opsional, via Shizuku)" else "Private DNS (optional, via Shizuku)",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(
                    PrivateDnsPreset.AUTO to (if (isId) "Default" else "Default"),
                    PrivateDnsPreset.CLOUDFLARE to "Cloudflare",
                    PrivateDnsPreset.GOOGLE to "Google"
                ).forEach { (preset, label) ->
                    PillChip(label, dnsPreset == preset, accent, modifier = Modifier.weight(1f)) {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { NetworkStabilizer.applyPrivateDnsPreset(preset) }
                            if (ok) {
                                dnsPreset = preset
                                val st = withContext(Dispatchers.IO) { NetworkStabilizer.readPrivateDns() }
                                dnsInfo = st?.let { "${it.mode} ${it.hostname}".trim() }
                            } else {
                                toast("Gagal mengubah Private DNS (cek Shizuku)", "Failed to change Private DNS (check Shizuku)")
                            }
                        }
                    }
                }
            }
            dnsInfo?.let {
                Spacer(Modifier.height(4.dp))
                Text("DNS: $it", color = EmeraldNeon, fontSize = 10.5.sp)
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { NetworkStabilizer.applyPrivateDnsPreset(PrivateDnsPreset.AUTO) }
                        if (ok) {
                            dnsPreset = PrivateDnsPreset.AUTO
                            dnsInfo = "opportunistic"
                            toast("Private DNS dikembalikan ke Otomatis", "Private DNS restored to Automatic")
                        } else {
                            toast("Gagal memulihkan Private DNS (cek Shizuku)", "Failed to restore Private DNS (check Shizuku)")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    if (isId) "Pulihkan DNS ke Otomatis" else "Restore DNS to Automatic",
                    color = AmberVolt,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // ---------------------------------------------------------------- Games
        CyberCard {
            SectionTitle(
                if (isId) "GAME LAUNCHER" else "GAME LAUNCHER",
                if (loading) "..." else "${games.size}",
                accent
            )
            Text(
                if (isId) "1-tap Mainkan: terapkan setting terbaik → Network Stabilizer → HUD → buka game. Setelah keluar game, semua tweak dipulihkan otomatis."
                else "1-tap Launch: apply best settings → Network Stabilizer → HUD → open the game. When you leave the game, every tweak is restored automatically.",
                color = TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp
            )
            if (!shizukuReady) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isId) "Tanpa Shizuku: Game Mode, refresh rate, dan data guard dilewati; HUD & Wi-Fi Lock tetap jalan."
                    else "Without Shizuku: Game Mode, refresh rate and data guard are skipped; HUD & Wi-Fi Lock still work.",
                    color = AmberVolt,
                    fontSize = 11.sp
                )
            }
        }

        if (!loading && games.isEmpty()) {
            CyberCard {
                Text(
                    if (isId) "Belum ada game terdeteksi. Tambahkan manual di bawah."
                    else "No games detected yet. Add one manually below.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        games.forEach { game ->
            GameCard(
                game = game,
                isId = isId,
                accent = accent,
                launching = launchingPkg == game.packageName,
                enabled = launchingPkg == null,
                onOpenPresets = { showPresets = true },
                onRemove = {
                    GameLauncher.removeManualGame(game.packageName)
                    reloadKey++
                },
                onLaunch = { mode ->
                    scope.launch {
                        launchingPkg = game.packageName
                        onRequestNotif()
                        val report = GameLauncher.prepareLaunch(context, game.packageName, mode)
                        launchingPkg = null
                        val intent = report.launchIntent
                        if (intent == null) {
                            toast("Game tidak bisa dibuka", "This game can't be launched")
                            return@launch
                        }
                        sessionActive = Prefs.sessionActive
                        sessionPkg = Prefs.sessionPackage
                        val started = runCatching { context.startActivity(intent) }.isSuccess
                        if (!started) {
                            withContext(Dispatchers.IO) { GameLauncher.restoreAll(context) }
                            sessionActive = Prefs.sessionActive
                            toast("Gagal membuka game", "Failed to open the game")
                        } else {
                            val parts = buildList {
                                if (report.shizukuApplied) add(if (isId) "Game Mode" else "Game Mode")
                                if (report.lockedHz > 0) add("${report.lockedHz}Hz")
                                if (report.network?.wifiLock == true) add("Wi-Fi Lock")
                                if (report.network?.bgGuard == true) add("BG Guard")
                                if (report.hudStarted) add("HUD")
                            }
                            val summary = parts.joinToString(" • ").ifBlank { if (isId) "tanpa tweak" else "no tweaks" }
                            toast("Mainkan: $summary", "Launching: $summary")
                            if (!report.hudStarted && !overlayGranted) {
                                toast("Izin overlay belum aktif — HUD tidak ditampilkan", "Overlay permission missing — HUD not shown")
                            }
                        }
                        onSessionChanged()
                    }
                }
            )
        }

        OutlinedButton(
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                if (isId) "+ Tambah Game Manual" else "+ Add Game Manually",
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp
            )
        }
    }

    if (showAdd) {
        AddGameDialog(
            isId = isId,
            onAdded = { reloadKey++ },
            onDismiss = { showAdd = false }
        )
    }
    if (showPresets) {
        GamePresetDialog(onDismiss = { showPresets = false })
    }
}

@Composable
private fun GameCard(
    game: InstalledGame,
    isId: Boolean,
    accent: Color,
    launching: Boolean,
    enabled: Boolean,
    onOpenPresets: () -> Unit,
    onRemove: () -> Unit,
    onLaunch: (GameLaunchMode) -> Unit
) {
    var mode by remember(game.packageName) {
        mutableStateOf(
            GameLaunchMode.entries.firstOrNull { it.name == Prefs.getGameLaunchMode(game.packageName) }
                ?: GameLaunchMode.AUTO_BEST
        )
    }
    CyberCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = game.icon
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = game.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(11.dp))
                )
            } else {
                Box(
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(11.dp)).background(CardSurfaceHigh),
                    contentAlignment = Alignment.Center
                ) { Text(game.label.take(1).uppercase(), color = TextPrimary, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    game.label,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    game.packageName,
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                game.presetName?.let {
                    Spacer(Modifier.height(3.dp))
                    StatusDotPill("Preset: $it", EmeraldNeon)
                }
            }
            if (game.isManual) {
                Text(
                    "✕",
                    color = CrimsonAccent,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable { onRemove() }.padding(8.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                GameLaunchMode.AUTO_BEST to "Auto Best",
                GameLaunchMode.MAX_PERFORMANCE to "Max Perf",
                GameLaunchMode.BALANCED to "Balanced"
            ).forEach { (m, label) ->
                PillChip(label, mode == m, accent, modifier = Modifier.weight(1f)) {
                    mode = m
                    Prefs.setGameLaunchMode(game.packageName, m)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = onOpenPresets,
                shape = RoundedCornerShape(11.dp)
            ) {
                Text(if (isId) "Preset" else "Preset", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { if (enabled) onLaunch(mode) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon)
            ) {
                Text(
                    if (launching) (if (isId) "Menyiapkan..." else "Preparing...")
                    else (if (isId) "Mainkan" else "Launch"),
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun AddGameDialog(
    isId: Boolean,
    onAdded: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledGame>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = GameLauncher.scanAddableApps(context)
        loading = false
    }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter { it.label.lowercase().contains(q) || it.packageName.contains(q) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121826))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    if (isId) "Tambah Game Manual" else "Add Game Manually",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    if (isId) "Pilih aplikasi yang belum terdeteksi sebagai game."
                    else "Pick an app that isn't detected as a game.",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(60) },
                    singleLine = true,
                    placeholder = { Text(if (isId) "Cari aplikasi..." else "Search apps...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (loading) {
                    Text(if (isId) "Memuat..." else "Loading...", color = Color(0xFF94A3B8), fontSize = 12.sp)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        GameLauncher.addManualGame(app.packageName)
                                        onAdded()
                                        onDismiss()
                                    }
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                app.icon?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(app.label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, color = Color(0xFF94A3B8), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Text(if (isId) "Tutup" else "Close", color = Color.White)
                }
            }
        }
    }
}
