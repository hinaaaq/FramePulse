package com.shin.framepulse

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    str: AppLocaleStrings = AppStrings.forLang(),
    onRequestNotif: () -> Unit,
    onSessionChanged: () -> Unit
) {
    item {
        GamesTabContent(isId, accent, shizukuReady, overlayGranted, str, onRequestNotif, onSessionChanged)
    }
}

@Composable
private fun GamesTabContent(
    isId: Boolean,
    accent: Color,
    shizukuReady: Boolean,
    overlayGranted: Boolean,
    str: AppLocaleStrings,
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
    var netGuardOn by remember { mutableStateOf(Prefs.netGuardActive) }
    var wifiScanOff by remember { mutableStateOf(Prefs.wifiScanModified) }
    var autoNetOnLaunch by remember { mutableStateOf(Prefs.netStabilizerOnLaunch) }
    var dnsPreset by remember { mutableStateOf(PrivateDnsPreset.fromName(Prefs.privateDnsPreset)) }
    var dnsInfo by remember { mutableStateOf<String?>(null) }
    var busyNet by remember { mutableStateOf(false) }
    var subTab by rememberSaveable { mutableIntStateOf(0) }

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
            netGuardOn = Prefs.netGuardActive
            wifiScanOff = Prefs.wifiScanModified
            stabilizerOn = NetworkStabilizer.manualOn
            delay(1_000L)
        }
    }

    fun toast(id: String, en: String) =
        Toast.makeText(context, if (isId) id else en, Toast.LENGTH_LONG).show()

    val theme = LocalAppTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SegmentedSubTabBar(
            tabs = listOf(str.subLauncher, str.subNetwork),
            selectedIndex = subTab,
            accent = accent,
            onSelect = { subTab = it }
        )

        if (sessionActive) {
            CyberCard(borderColor = EmeraldNeon.copy(alpha = 0.55f), accentGlow = EmeraldNeon) {
                SectionTitle(
                    str.activeSessionTitle,
                    sessionPkg.substringAfterLast('.').uppercase(),
                    EmeraldNeon,
                    iconType = "bolt"
                )
                Text(
                    str.activeSessionDesc,
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val done = withContext(Dispatchers.IO) { GameLauncher.restoreAll() }
                            sessionActive = Prefs.sessionActive
                            onSessionChanged()
                            if (done) toast("Semua tweak dipulihkan", "All tweaks restored")
                            else toast("Sebagian belum pulih: aktifkan Shizuku lalu coba lagi", "Some tweaks pending: enable Shizuku and retry")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.55f))
                ) {
                    Text(
                        str.endSessionRestore,
                        color = EmeraldNeon,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (subTab == 1) {
            val netActive = stabilizerOn || sessionActive
            val netBtnBg by animateColorAsState(
                targetValue = if (stabilizerOn) theme.surfaceElevated else accent,
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "net_btn_bg"
            )
            CyberCard(
                borderColor = if (netActive) EmeraldNeon.copy(alpha = 0.45f) else theme.borderSubtle,
                accentGlow = if (netActive) EmeraldNeon else null
            ) {
                SectionTitle(
                    str.netStabilizerTitle,
                    if (netActive) str.statusActive else str.statusIdle,
                    if (netActive) EmeraldNeon else accent,
                    iconType = "wifi"
                )
                Text(
                    str.netStabilizerDesc,
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusDotPill("Wi-Fi Lock", if (wifiLockHeld) EmeraldNeon else TextSecondary)
                    StatusDotPill("BG Guard", if (netGuardOn) EmeraldNeon else TextSecondary)
                    StatusDotPill("Scan OFF", if (wifiScanOff) EmeraldNeon else TextSecondary)
                }
                if (!shizukuReady) {
                    Spacer(Modifier.height(7.dp))
                    Text(
                        str.shizukuOffNetHint,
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
                            val restoreOk = withContext(Dispatchers.IO) {
                                if (turnOn) {
                                    NetworkStabilizer.manualOn = true
                                    NetworkStabilizer.activate(context, Prefs.lastGamePackage.ifBlank { null })
                                    true
                                } else {
                                    val ok = NetworkStabilizer.deactivate()
                                    if (ok) NetworkStabilizer.manualOn = false
                                    ok
                                }
                            }
                            stabilizerOn = NetworkStabilizer.manualOn
                            wifiLockHeld = NetworkStabilizer.isWifiLockHeld()
                            netGuardOn = Prefs.netGuardActive
                            wifiScanOff = Prefs.wifiScanModified
                            if (!turnOn && !restoreOk) {
                                toast(
                                    "Shizuku belum aktif: sebagian aturan jaringan belum bisa dipulihkan",
                                    "Shizuku inactive: some network tweaks are still pending restore"
                                )
                            }
                            busyNet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = netBtnBg)
                ) {
                    Text(
                        if (stabilizerOn) str.deactivateNow else str.activateNow,
                        color = if (stabilizerOn) TextPrimary else contrastOn(accent),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                ToggleRow(
                    str.autoEnableOnGame,
                    autoNetOnLaunch,
                    accent
                ) {
                    autoNetOnLaunch = it
                    Prefs.netStabilizerOnLaunch = it
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    str.privateDnsLabel,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        PrivateDnsPreset.AUTO to "Default",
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
                    Spacer(Modifier.height(5.dp))
                    Text("DNS: $it", color = EmeraldNeon, fontSize = 10.5.sp)
                }
                Spacer(Modifier.height(8.dp))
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, theme.borderSubtle)
                ) {
                    Text(
                        str.restoreDnsAuto,
                        color = TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            CyberCard {
                SectionTitle(
                    str.gameLauncherTitle,
                    if (loading) "..." else "${games.size}",
                    accent,
                    iconType = "gamepad"
                )
                Text(
                    str.gameLauncherDesc,
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                if (!shizukuReady) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        str.gameLauncherNoShizuku,
                        color = AmberVolt,
                        fontSize = 11.sp
                    )
                }
            }

            if (loading) {
                CyberCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusDotPill(
                            label = if (isId) "Memindai game terpasang..." else "Scanning installed games...",
                            color = accent,
                            pulsing = true
                        )
                    }
                }
            } else if (games.isEmpty()) {
                CyberCard {
                    Text(
                        if (isId) "Belum ada game terdeteksi. Tambahkan manual lewat tombol di bawah."
                        else "No games detected yet. Add one manually using the button below.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            games.forEach { game ->
                key(game.packageName) {
                    GameCard(
                        game = game,
                        isId = isId,
                        accent = accent,
                        isActiveSession = sessionActive && sessionPkg == game.packageName,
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
                                    withContext(Dispatchers.IO) { GameLauncher.restoreAll() }
                                    sessionActive = Prefs.sessionActive
                                    toast("Gagal membuka game", "Failed to open the game")
                                } else {
                                    val parts = buildList {
                                        if (report.shizukuApplied) add("Game Mode")
                                        if (report.lockedHz > 0) add("${report.lockedHz}Hz")
                                        if (report.network?.wifiLock == true) add("Wi-Fi Lock")
                                        if (report.network?.bgGuard == true) add("BG Guard")
                                        if (report.hudStarted) add("HUD")
                                    }
                                    val summary = parts.joinToString(" • ").ifBlank { if (isId) "tanpa tweak" else "no tweaks" }
                                    toast("Mainkan: $summary", "Launching: $summary")
                                    if (!report.hudStarted && !overlayGranted) {
                                        toast("Izin overlay belum aktif: HUD tidak ditampilkan", "Overlay permission missing: HUD not shown")
                                    }
                                }
                                onSessionChanged()
                            }
                        }
                    )
                }
            }

            OutlinedButton(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    if (isId) "+ Tambah Aplikasi / Game" else "+ Add App / Game",
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
            }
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
    isActiveSession: Boolean,
    launching: Boolean,
    enabled: Boolean,
    onOpenPresets: () -> Unit,
    onRemove: () -> Unit,
    onLaunch: (GameLaunchMode) -> Unit
) {
    val theme = LocalAppTheme.current
    var mode by remember(game.packageName) {
        mutableStateOf(
            GameLaunchMode.entries.firstOrNull { it.name == Prefs.getGameLaunchMode(game.packageName) }
                ?: GameLaunchMode.AUTO_BEST
        )
    }
    CyberCard(
        borderColor = if (isActiveSession) EmeraldNeon.copy(alpha = 0.55f) else Color.Unspecified,
        accentGlow = if (isActiveSession) EmeraldNeon else null
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = game.icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(theme.surfaceElevated)
                    .border(1.dp, if (isActiveSession) EmeraldNeon.copy(alpha = 0.5f) else theme.borderSubtle, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = game.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(13.dp))
                    )
                } else {
                    Text(game.label.take(1).uppercase(), color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    game.label,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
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
                    Spacer(Modifier.height(4.dp))
                    StatusDotPill("Preset: $it", accent, pulsing = false)
                }
            }
            if (game.isManual) {
                val removeLabel = if (isId) "Hapus ${game.label}" else "Remove ${game.label}"
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .semantics { contentDescription = removeLabel }
                        .tactileClickable(role = Role.Button, onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "✕",
                        color = CrimsonAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(11.dp))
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
                modifier = Modifier.heightIn(min = 44.dp),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                MiniVectorIcon("sliders", accent, Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("Preset", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            val launchFg = contrastOn(accent)
            Button(
                onClick = { if (enabled) onLaunch(mode) },
                enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                if (!launching) {
                    MiniVectorIcon("play", launchFg, Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (launching) (if (isId) "Menyiapkan..." else "Preparing...")
                    else (if (isId) "Mainkan" else "Launch"),
                    color = launchFg,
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
    val theme = LocalAppTheme.current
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
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = theme.cardBg),
            border = BorderStroke(1.dp, theme.borderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    if (isId) "Tambah Game Manual" else "Add Game Manually",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (isId) "Pilih aplikasi yang belum terdeteksi sebagai game."
                    else "Pick an app that isn't detected as a game.",
                    color = TextSecondary,
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(60) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(if (isId) "Cari aplikasi" else "Search apps", fontSize = 11.sp) },
                    placeholder = { Text(if (isId) "Nama aplikasi atau paket..." else "App or package name...", color = TextMuted, fontSize = 13.sp) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            val clearDesc = if (isId) "Bersihkan pencarian" else "Clear search"
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .semantics { contentDescription = clearDesc }
                                    .tactileClickable(role = Role.Button) { query = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✕", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.borderSubtle,
                        focusedLabelColor = theme.accent,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = theme.accent,
                        focusedContainerColor = theme.bgDark.copy(alpha = 0.6f),
                        unfocusedContainerColor = theme.bgDark.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (loading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                        StatusDotPill(
                            label = if (isId) "Memuat daftar aplikasi..." else "Loading installed apps...",
                            color = theme.accent,
                            pulsing = true
                        )
                    }
                } else if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (isId) "Aplikasi tidak ditemukan." else "No matching apps found.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(theme.surfaceElevated)
                                    .border(1.dp, theme.borderSubtle.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                                    .tactileClickable(role = Role.Button) {
                                        GameLauncher.addManualGame(app.packageName)
                                        onAdded()
                                        onDismiss()
                                    }
                                    .padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                app.icon?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, color = TextSecondary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, theme.borderSubtle)
                ) {
                    Text(if (isId) "Tutup" else "Close", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
