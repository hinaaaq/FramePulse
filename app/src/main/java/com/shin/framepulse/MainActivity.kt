package com.shin.framepulse

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.shin.framepulse.benchmark.BenchmarkComparison
import com.shin.framepulse.v110.FramePulseSessionInsights
import com.shin.framepulse.v110.FramePulseV110Bridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            Thread { runCatching { ShizukuPerformanceTweaks.healLegacyDownscaleOverrides() } }.start()
        }
        runOnUiThread {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(
                    this,
                    AppStrings.pick(
                        en = "Shizuku connected: True Game FPS & Tweaks ready",
                        id = "Shizuku terhubung: True Game FPS & Tweaks siap",
                        ja = "Shizuku接続完了: 実ゲームFPSと調整機能が利用可能",
                        es = "Shizuku conectado: FPS real de juegos y ajustes listos",
                        pt = "Shizuku conectado: FPS real de jogos e ajustes prontos"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    AppStrings.pick(
                        en = "Shizuku permission denied",
                        id = "Izin Shizuku ditolak",
                        ja = "Shizukuの権限が拒否されました",
                        es = "Permiso de Shizuku denegado",
                        pt = "Permissão do Shizuku negada"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        try {
            Shizuku.addRequestPermissionResultListener(shizukuListener)
        } catch (_: Throwable) {}

        setContent {
            FramePulseProApp(
                onRequestNotif = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }
    }

    override fun onDestroy() {
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuListener)
        } catch (_: Throwable) {}
        super.onDestroy()
    }
}

@Composable
fun FramePulseProApp(onRequestNotif: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hapticView = LocalView.current

    var langPref by remember { mutableStateOf(Prefs.appLanguage) }
    val resolvedLang = remember(langPref) { AppStrings.resolveLangCode(langPref) }
    val isId = resolvedLang == "id"
    val str = remember(langPref) { AppStrings.forLang(langPref) }

    var globalOwnerFlag by remember { mutableStateOf(SupportConfig.isOwnerEmail(Prefs.linkedGoogleEmail)) }

    var activeAppTheme by remember(globalOwnerFlag) {
        mutableStateOf(AppThemeManager.loadTheme(context, globalOwnerFlag))
    }
    var activeAppFont by remember { mutableStateOf(AppThemeManager.loadFont(context)) }
    val appTypography = remember(activeAppFont) { buildFramePulseTypography(activeAppFont.fontFamily) }

    CompositionLocalProvider(LocalAppTheme provides activeAppTheme) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = activeAppTheme.accent,
            secondary = activeAppTheme.accentSecondary,
            background = activeAppTheme.bgDark,
            surface = activeAppTheme.cardBg,
            surfaceVariant = activeAppTheme.surfaceElevated,
            outline = activeAppTheme.borderSubtle
        ),
        typography = appTypography
    ) {
        val currentAppVersion = remember {
            runCatching {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
            }.getOrDefault("1.0.0")
        }

        var hasChosenLang by remember { mutableStateOf(Prefs.hasChosenLanguage || Prefs.hasSeenWelcome) }
        if (!hasChosenLang) {
            FirstLaunchLanguageScreen(
                onSelectLanguage = { chosen ->
                    Prefs.appLanguage = chosen
                    Prefs.hasChosenLanguage = true
                    langPref = chosen
                    hasChosenLang = true
                }
            )
            return@MaterialTheme
        }

        var showWelcome by remember { mutableStateOf(!Prefs.hasSeenWelcome) }
        if (showWelcome) {
            WelcomeOnboardingScreen(
                onFinish = {
                    Prefs.hasSeenWelcome = true
                    Prefs.hasChosenLanguage = true
                    Prefs.lastSeenVersionName = currentAppVersion
                    globalOwnerFlag = SupportConfig.isOwnerEmail(Prefs.linkedGoogleEmail)
                    showWelcome = false
                }
            )
            return@MaterialTheme
        }

        var showProDialog by remember { mutableStateOf(false) }
        var showWhatsNew by remember {
            mutableStateOf(Prefs.hasSeenWelcome && Prefs.lastSeenVersionName != currentAppVersion)
        }
        if (showWhatsNew) {
            WhatsNewUpdateDialog(
                versionName = currentAppVersion,
                onDismiss = {
                    Prefs.lastSeenVersionName = currentAppVersion
                    showWhatsNew = false
                }
            )
        }

        var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
        val updateCheckScope = rememberCoroutineScope()
        var isCheckingUpdate by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { availableUpdate = UpdateChecker.checkLatest(context) }

        var isAppForeground by remember { mutableStateOf(true) }
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        var monitorSubTab by rememberSaveable { mutableIntStateOf(0) }
        var setupSubTab by rememberSaveable { mutableIntStateOf(0) }
        var showHomePresets by remember { mutableStateOf(false) }
        var showHomeLeaderboard by remember { mutableStateOf(false) }
        var showHomeThemes by remember { mutableStateOf(false) }
        var showHomeAbout by remember { mutableStateOf(false) }

        var telemetry by remember { mutableStateOf(TelemetryHub.latest) }
        var fpsHistory by remember { mutableStateOf<List<Int>>(emptyList()) }

        var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
        var serviceRunning by remember { mutableStateOf(OverlayService.isRunning) }
        var touchLocked by remember { mutableStateOf(OverlayService.isTouchLocked) }
        var shizukuBinderAlive by remember { mutableStateOf(false) }
        var shizukuConnected by remember { mutableStateOf(false) }

        var isRecording by remember { mutableStateOf(TelemetryHub.isRecording) }
        var recElapsedSec by remember { mutableIntStateOf(TelemetryHub.getRecordingElapsedSec()) }
        var benchmarkHistory by remember { mutableStateOf(TelemetryHub.loadHistory()) }
        var latestComparison by remember { mutableStateOf<BenchmarkComparison?>(null) }
        var isExportingBenchmark by remember { mutableStateOf(false) }
        var lastCrashLog by remember { mutableStateOf(Prefs.lastCrashLog) }

        var turboAutoBoost by remember { mutableStateOf(Prefs.turboAutoBoost) }
        var turboFixedPerf by remember { mutableStateOf(Prefs.turboFixedPerf) }
        var thermalLimitC by remember { mutableFloatStateOf(Prefs.turboThermalLimitC) }
        var fixedPerfLive by remember { mutableStateOf(GameBooster.isFixedPerfActive) }
        var thermalCooldown by remember { mutableStateOf(GameBooster.isThermalCooldown) }
        var boostStatusText by remember { mutableStateOf(GameBooster.lastBoostSummary) }
        var isBoosting by remember { mutableStateOf(false) }
        var isCompilingArt by remember { mutableStateOf(false) }
        var lastGamePkg by remember { mutableStateOf(Prefs.lastGamePackage) }

        // Hoisted Setup & Shizuku tweak states so they stay 100% synced across tab switches & resets
        var autoShowGames by remember { mutableStateOf(Prefs.autoShowHudInGames) }
        var thermalWarn by remember { mutableStateOf(Prefs.thermalWarningEnabled) }
        var visualMode by remember { mutableStateOf(Prefs.gamingVisualMode) }
        var lockedHz by remember { mutableIntStateOf(Prefs.lockedRefreshRateHz) }

        var layoutMode by remember { mutableStateOf(Prefs.layoutMode) }
        var hudStyle by remember { mutableStateOf(Prefs.hudStyle) }
        var fontStyle by remember { mutableStateOf(Prefs.fontStyle) }
        var themeMode by remember { mutableStateOf(Prefs.themeMode) }
        var bgAlpha by remember { mutableIntStateOf(Prefs.bgAlpha) }
        var textSizeSp by remember { mutableFloatStateOf(Prefs.textSizeSp) }
        var intervalMs by remember { mutableLongStateOf(Prefs.updateIntervalMs) }
        var graphMaxFps by remember { mutableIntStateOf(Prefs.graphMaxFps) }
        var showHudGraph by remember { mutableStateOf(Prefs.showHudGraph) }
        var snapToEdge by remember { mutableStateOf(Prefs.snapToEdge) }

        val isLandscapeConfig = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        var posFx by remember(isLandscapeConfig) { mutableFloatStateOf(Prefs.getPosFractionX(isLandscapeConfig)) }
        var posFy by remember(isLandscapeConfig) { mutableFloatStateOf(Prefs.getPosFractionY(isLandscapeConfig)) }

        var sFps by remember { mutableStateOf(Prefs.showFps) }
        var sFrameTime by remember { mutableStateOf(Prefs.showFrameTime) }
        var sCpu by remember { mutableStateOf(Prefs.showCpu) }
        var sClock by remember { mutableStateOf(Prefs.showClock) }
        var sGpu by remember { mutableStateOf(Prefs.showGpu) }
        var sRam by remember { mutableStateOf(Prefs.showRam) }
        var sTemp by remember { mutableStateOf(Prefs.showTemp) }
        var sBatt by remember { mutableStateOf(Prefs.showBatteryPct) }
        var sWatt by remember { mutableStateOf(Prefs.showWatt) }
        var sNet by remember { mutableStateOf(Prefs.showNet) }
        var sPing by remember { mutableStateOf(Prefs.showPing) }

        val activeAccent = activeAppTheme.accent
        val localMonitor = remember { SystemMonitor(context) }
        val uiScope = rememberCoroutineScope()

        fun syncUiFromPrefs() {
            langPref = Prefs.appLanguage
            layoutMode = Prefs.layoutMode
            hudStyle = Prefs.hudStyle
            fontStyle = Prefs.fontStyle
            themeMode = Prefs.themeMode
            bgAlpha = Prefs.bgAlpha
            textSizeSp = Prefs.textSizeSp
            intervalMs = Prefs.updateIntervalMs
            graphMaxFps = Prefs.graphMaxFps
            showHudGraph = Prefs.showHudGraph
            snapToEdge = Prefs.snapToEdge
            posFx = Prefs.getPosFractionX(isLandscapeConfig)
            posFy = Prefs.getPosFractionY(isLandscapeConfig)
            sFps = Prefs.showFps
            sFrameTime = Prefs.showFrameTime
            sCpu = Prefs.showCpu
            sClock = Prefs.showClock
            sGpu = Prefs.showGpu
            sRam = Prefs.showRam
            sTemp = Prefs.showTemp
            sBatt = Prefs.showBatteryPct
            sWatt = Prefs.showWatt
            sNet = Prefs.showNet
            sPing = Prefs.showPing
            turboAutoBoost = Prefs.turboAutoBoost
            turboFixedPerf = Prefs.turboFixedPerf
            thermalLimitC = Prefs.turboThermalLimitC
            autoShowGames = Prefs.autoShowHudInGames
            thermalWarn = Prefs.thermalWarningEnabled
            visualMode = Prefs.gamingVisualMode
            lockedHz = Prefs.lockedRefreshRateHz
            lastGamePkg = Prefs.lastGamePackage
            if (GameBooster.lastBoostSummary.isNotBlank()) {
                boostStatusText = GameBooster.lastBoostSummary
            }
        }

        fun pushOverlayUpdate() {
            if (OverlayService.isRunning) {
                runCatching {
                    context.startService(Intent(context, OverlayService::class.java).apply {
                        action = OverlayService.ACTION_UPDATE_CONFIG
                    })
                }
            }
        }

        LaunchedEffect(benchmarkHistory.size) {
            latestComparison = withContext(Dispatchers.IO) {
                runCatching { FramePulseV110Bridge(context).latestComparison() }.getOrNull()
            }
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        isAppForeground = true
                        TelemetryHub.isAppForeground = true
                        if (!OverlayService.isRunning) localMonitor.start()
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        isAppForeground = true
                        TelemetryHub.isAppForeground = true
                        overlayGranted = Settings.canDrawOverlays(context)
                        serviceRunning = OverlayService.isRunning
                        // Undo orphaned session tweaks and clear sticky game downscale overrides.
                        Thread {
                            runCatching { GameLauncher.recoverIfOrphaned() }
                            runCatching { ShizukuPerformanceTweaks.healLegacyDownscaleOverrides() }
                        }.start()
                        touchLocked = OverlayService.isTouchLocked
                        shizukuBinderAlive = localMonitor.isShizukuBinderAlive()
                        shizukuConnected = localMonitor.isShizukuReady()
                        benchmarkHistory = TelemetryHub.loadHistory()
                        lastCrashLog = Prefs.lastCrashLog
                        syncUiFromPrefs()
                        globalOwnerFlag = SupportConfig.isOwnerEmail(Prefs.linkedGoogleEmail)
                        if (OverlayService.isRunning) {
                            if (localMonitor.isRunning()) localMonitor.stop()
                        } else {
                            localMonitor.start()
                        }
                    }
                    Lifecycle.Event.ON_STOP -> {
                        isAppForeground = false
                        TelemetryHub.isAppForeground = false
                        localMonitor.stop()
                    }
                    else -> {}
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                localMonitor.stop()
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(isAppForeground, isLandscapeConfig) {
            while (isAppForeground) {
                val running = OverlayService.isRunning
                if (running && localMonitor.isRunning()) localMonitor.stop()
                val data = if (running) {
                    TelemetryHub.latest
                } else {
                    withContext(Dispatchers.IO) {
                        try { localMonitor.collect() } catch (_: Throwable) { TelemetryHub.latest }
                    }
                }
                val prevRec = isRecording
                val nowRec = TelemetryHub.isRecording
                if (prevRec && !nowRec) {
                    benchmarkHistory = TelemetryHub.loadHistory()
                }
                telemetry = data
                fpsHistory = TelemetryHub.getFpsHistorySnapshot()
                serviceRunning = running
                touchLocked = OverlayService.isTouchLocked
                isRecording = nowRec
                recElapsedSec = TelemetryHub.getRecordingElapsedSec()
                shizukuBinderAlive = localMonitor.isShizukuBinderAlive()
                shizukuConnected = localMonitor.isShizukuReady()
                fixedPerfLive = GameBooster.isFixedPerfActive
                thermalCooldown = GameBooster.isThermalCooldown
                if (Prefs.layoutMode != layoutMode) layoutMode = Prefs.layoutMode
                val curFx = Prefs.getPosFractionX(isLandscapeConfig)
                val curFy = Prefs.getPosFractionY(isLandscapeConfig)
                if (abs(curFx - posFx) > 0.005f) posFx = curFx
                if (abs(curFy - posFy) > 0.005f) posFy = curFy
                if (GameBooster.lastBoostSummary.isNotBlank()) boostStatusText = GameBooster.lastBoostSummary
                val latestPkg = Prefs.lastGamePackage
                if (latestPkg.isNotBlank()) lastGamePkg = latestPkg
                delay(500L)
            }
        }

        val effectiveGraphMax = if (graphMaxFps > 0) graphMaxFps else telemetry.displayRefreshHz
        val reducedMotion = rememberReducedMotion()

        if (showProDialog) {
            ProSupporterDialog(
                str = str,
                isOwner = globalOwnerFlag,
                accent = activeAccent,
                onPresetApplied = { syncUiFromPrefs() },
                onDismiss = { showProDialog = false },
                onOwnerChanged = { owner ->
                    globalOwnerFlag = owner
                    pushOverlayUpdate()
                }
            )
        }
        if (showHomePresets) {
            GamePresetDialog(
                onApplied = { syncUiFromPrefs() },
                onDismiss = { showHomePresets = false }
            )
        }
        if (showHomeLeaderboard) {
            val lbEmail = Prefs.linkedGoogleEmail
            LeaderboardDialog(
                email = lbEmail,
                isOwner = SupportConfig.isOwnerEmail(lbEmail),
                onDismiss = { showHomeLeaderboard = false }
            )
        }
        if (showHomeThemes) {
            ThemePickerDialog(
                currentTheme = activeAppTheme,
                isOwner = globalOwnerFlag,
                onSelect = { activeAppTheme = it },
                onFontSelect = { activeAppFont = it },
                onDismiss = { showHomeThemes = false }
            )
        }
        if (showHomeAbout) {
            AboutAppDialog(
                isOwner = globalOwnerFlag,
                onDismiss = { showHomeAbout = false }
            )
        }

        Scaffold(
            containerColor = activeAppTheme.bgDark,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth().background(activeAppTheme.cardBg)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .tactileClickable(role = Role.Button) { showProDialog = true }
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FramePulseLogoMark(accent = activeAccent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "FramePulse",
                                        color = TextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    val isBetaBuild = currentAppVersion.contains("beta", ignoreCase = true)
                                    val badgeTxt = when {
                                        globalOwnerFlag -> "OWNER"
                                        isBetaBuild -> "BETA"
                                        else -> "v$currentAppVersion"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(activeAccent.copy(alpha = 0.14f))
                                            .border(1.dp, activeAccent.copy(alpha = 0.36f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    ) {
                                        Text(badgeTxt, color = activeAccent, fontSize = 8.8.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                val engineText = when {
                                    telemetry.isTrueGameFps && telemetry.activeSurfaceName.isNotBlank() -> "${str.modeAccurate} • ${telemetry.activeSurfaceName}"
                                    shizukuConnected -> "Shizuku • ${telemetry.displayRefreshHz}Hz"
                                    else -> "${str.modeStandard} • ${telemetry.displayRefreshHz}Hz"
                                }
                                StatusDotPill(
                                    label = engineText,
                                    color = if (shizukuConnected) activeAccent else TextSecondary,
                                    pulsing = isRecording
                                )
                            }
                        }

                        val hudBtnBg by animateColorAsState(
                            targetValue = if (serviceRunning) CrimsonAccent else activeAppTheme.accent,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "hud_btn_bg"
                        )
                        Button(
                            onClick = {
                                hapticView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                if (!Settings.canDrawOverlays(context)) {
                                    Toast.makeText(context, str.needOverlayPerm, Toast.LENGTH_SHORT).show()
                                    selectedTab = 3
                                    return@Button
                                }
                                onRequestNotif()
                                if (OverlayService.isRunning) {
                                    context.stopService(Intent(context, OverlayService::class.java))
                                    serviceRunning = false
                                    localMonitor.start()
                                } else {
                                    localMonitor.stop()
                                    runCatching {
                                        ContextCompat.startForegroundService(
                                            context,
                                            Intent(context, OverlayService::class.java).apply {
                                                action = OverlayService.ACTION_START
                                            }
                                        )
                                        serviceRunning = true
                                    }
                                }
                                FramePulseWidgetProvider.refreshAll(context)
                            },
                            modifier = Modifier.heightIn(min = 44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = hudBtnBg
                            ),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = if (serviceRunning) str.stopHud else str.startHud,
                                color = contrastOn(hudBtnBg),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.3.sp
                            )
                        }
                    }
                    HorizontalDivider(color = activeAppTheme.borderSubtle.copy(alpha = 0.7f))
                }
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth().background(activeAppTheme.cardBg)) {
                    HorizontalDivider(color = activeAppTheme.borderSubtle.copy(alpha = 0.7f))
                    NavigationBar(
                        containerColor = activeAppTheme.cardBg,
                        tonalElevation = 0.dp
                    ) {
                        // (tab id, label) in display order. Ids: 0 Monitor, 4 Games, 1 Studio, 2 Sensors, 3 Setup.
                        val tabs = listOf(
                            0 to str.tabMonitor,
                            4 to str.tabGames,
                            1 to str.tabStudio,
                            2 to str.tabSensors,
                            3 to str.tabSetup
                        )
                        tabs.forEach { (idx, label) ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (selectedTab != idx) {
                                        hapticView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedTab = idx
                                    }
                                },
                                icon = {
                                    NavVectorIcon(
                                        index = idx,
                                        tint = if (selected) activeAccent else TextSecondary,
                                        selected = selected
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = activeAccent,
                                    selectedTextColor = activeAccent,
                                    indicatorColor = activeAccent.copy(alpha = 0.14f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it / 28 }) togetherWith
                            fadeOut(tween(110, easing = FastOutSlowInEasing))
                    }
                },
                label = "tab_transition"
            ) { activeTab ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        item {
                            availableUpdate?.let { upd ->
                                UpdateAvailableBanner(
                                    info = upd,
                                    accent = activeAccent,
                                    onDismiss = { availableUpdate = null }
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                            SegmentedSubTabBar(
                                tabs = listOf(str.subOverview, str.subBoost, str.subHardware),
                                selectedIndex = monitorSubTab,
                                accent = activeAccent,
                                onSelect = { monitorSubTab = it }
                            )
                        }

                        if (monitorSubTab == 0) {
                        item {
                            ProHomeCommandHub(
                                theme = activeAppTheme,
                                fontFamily = activeAppFont.fontFamily,
                                str = str,
                                onOpenPresets = { showHomePresets = true },
                                onOpenLeaderboard = { showHomeLeaderboard = true },
                                onOpenThemes = { showHomeThemes = true },
                                onOpenAbout = { showHomeAbout = true }
                            )
                        }

                        item {
                            CyberCard(
                                accentGlow = activeAccent
                            ) {
                                SectionTitle(
                                    title = str.realTimeFramePacing,
                                    badge = if (telemetry.isTrueGameFps) str.modeAccurate else str.modeStandard,
                                    accent = activeAccent,
                                    iconType = "pulse"
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        val heroFpsColor by animateColorAsState(
                                            targetValue = when {
                                                telemetry.fps >= 50 -> TextPrimary
                                                telemetry.fps >= 30 -> AmberVolt
                                                else -> CrimsonAccent
                                            },
                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                            label = "hero_fps_col"
                                        )
                                        Text(
                                            text = "${telemetry.fps}",
                                            color = heroFpsColor,
                                            fontSize = 52.sp,
                                            letterSpacing = (-1.5).sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = FontFamily.Monospace,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                        Text(
                                            text = " FPS",
                                            color = TextSecondary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(bottom = 11.dp)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f ms", telemetry.frameTimeMs),
                                            color = TextPrimary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                        val lowInfo = if (telemetry.isTrueGameFps && telemetry.onePercentLowFps > 0) {
                                            "1% Low ${telemetry.onePercentLowFps} • "
                                        } else ""
                                        Text(
                                            text = "$lowInfo${str.displayLabel} ${telemetry.displayRefreshHz}Hz • Cap $effectiveGraphMax",
                                            color = TextSecondary,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                ComposeSparkline(
                                    points = fpsHistory,
                                    accent = activeAccent,
                                    maxScaleFps = effectiveGraphMax
                                )
                            }
                        }

                        }

                        if (monitorSubTab == 2) {
                        item {
                            val caps = CapabilityEngine.inspect(
                                context = context,
                                telemetry = telemetry,
                                shizukuBinderOverride = shizukuBinderAlive,
                                shizukuGrantedOverride = shizukuConnected
                            )
                            CapabilityStatusCard(
                                caps = caps,
                                accent = activeAccent,
                                str = str,
                                onOpenSetup = { selectedTab = 3 }
                            )
                        }
                        }

                        if (monitorSubTab == 1) {
                        item {
                            val turboBadge = when {
                                thermalCooldown -> str.statusCooldown
                                fixedPerfLive -> str.statusActive
                                turboAutoBoost -> str.statusAuto
                                else -> str.statusNeedsShizuku
                            }
                            val turboBadgeColor = when {
                                thermalCooldown -> AmberVolt
                                else -> activeAccent
                            }
                            CyberCard(
                                accentGlow = if (fixedPerfLive) activeAccent else null
                            ) {
                                SectionTitle(str.gameTurboEngine, turboBadge, turboBadgeColor, iconType = "bolt")
                                val targetShort = lastGamePkg.substringAfterLast('.').ifBlank { str.autoWhilePlaying }
                                Text(
                                    text = "${str.targetGame}: $targetShort • ${str.thermalGuard}: ${thermalLimitC.roundToInt()}°C",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                if (boostStatusText.isNotBlank()) {
                                    Spacer(Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(EmeraldNeon.copy(alpha = 0.10f))
                                            .border(1.dp, EmeraldNeon.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = boostStatusText,
                                            color = EmeraldNeon,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        enabled = !isBoosting,
                                        onClick = {
                                            val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                            if (prompt != null) {
                                                Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            isBoosting = true
                                            uiScope.launch {
                                                val res = withContext(Dispatchers.IO) {
                                                    GameBooster.runQuickBoost(
                                                        context = context,
                                                        enableFixedPerf = Prefs.turboFixedPerf
                                                    )
                                                }
                                                boostStatusText = res.summaryMessage
                                                fixedPerfLive = GameBooster.isFixedPerfActive
                                                thermalCooldown = GameBooster.isThermalCooldown
                                                isBoosting = false
                                                Toast.makeText(context, res.summaryMessage, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = activeAppTheme.accent)
                                    ) {
                                        Text(
                                            text = if (isBoosting) str.boosting else str.boostNow,
                                            color = contrastOn(activeAppTheme.accent),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Button(
                                        enabled = !isCompilingArt,
                                        onClick = {
                                            val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                            if (prompt != null) {
                                                Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            isCompilingArt = true
                                            uiScope.launch {
                                                val msg = withContext(Dispatchers.IO) {
                                                    GameBooster.optimizeGameArtProfile(GameBooster.resolveTargetGamePackage())
                                                }
                                                boostStatusText = msg
                                                isCompilingArt = false
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = activeAppTheme.surfaceElevated)
                                    ) {
                                        Text(
                                            text = if (isCompilingArt) str.optimizing else str.artCompile,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                ToggleRow(str.autoBoostLabel, turboAutoBoost, activeAccent) {
                                    turboAutoBoost = it
                                    Prefs.turboAutoBoost = it
                                }
                                ToggleRow(str.fixedPerfLabel, turboFixedPerf, activeAccent) { enabled ->
                                    if (enabled) {
                                        val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                        if (prompt != null) {
                                            Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                            return@ToggleRow
                                        }
                                    }
                                    turboFixedPerf = enabled
                                    Prefs.turboFixedPerf = enabled
                                    uiScope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            GameBooster.setFixedPerformanceMode(enabled)
                                        }
                                        fixedPerfLive = GameBooster.isFixedPerfActive
                                        val msg = when {
                                            !enabled -> AppStrings.pick(
                                                en = "Fixed Performance Mode OFF",
                                                id = "Fixed Performance Mode nonaktif",
                                                ja = "固定パフォーマンスモード OFF",
                                                es = "Modo de rendimiento fijo INACTIVO",
                                                pt = "Modo de desempenho fixo INATIVO"
                                            )
                                            ok -> AppStrings.pick(
                                                en = "Fixed Performance Mode ON (Guard ${thermalLimitC.roundToInt()}°C)",
                                                id = "Fixed Performance Mode aktif (Guard ${thermalLimitC.roundToInt()}°C)",
                                                ja = "固定パフォーマンスモード ON (上限 ${thermalLimitC.roundToInt()}°C)",
                                                es = "Modo de rendimiento fijo ACTIVO (límite ${thermalLimitC.roundToInt()}°C)",
                                                pt = "Modo de desempenho fixo ATIVO (limite ${thermalLimitC.roundToInt()}°C)"
                                            )
                                            else -> {
                                                turboFixedPerf = false
                                                Prefs.turboFixedPerf = false
                                                AppStrings.pick(
                                                    en = "Fixed Perf HAL unsupported on this device",
                                                    id = "Fixed Perf HAL tidak didukung di perangkat ini",
                                                    ja = "この端末は固定パフォーマンスHAL非対応です",
                                                    es = "HAL de rendimiento fijo no compatible en este dispositivo",
                                                    pt = "HAL de desempenho fixo não suportado neste dispositivo"
                                                )
                                            }
                                        }
                                        boostStatusText = msg
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(str.thermalLimitTitle, color = TextSecondary, fontSize = 10.5.sp)
                                Spacer(Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(41f to str.coolPreset, 43f to str.idealPreset, 45f to str.maxPreset).forEach { (lim, lbl) ->
                                        PillChip(
                                            label = lbl,
                                            selected = thermalLimitC.roundToInt() == lim.roundToInt(),
                                            accent = activeAccent,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            thermalLimitC = lim
                                            Prefs.turboThermalLimitC = lim
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        layoutMode = Prefs.LAYOUT_MINI
                                        hudStyle = Prefs.STYLE_MINIMAL
                                        intervalMs = 1000L
                                        showHudGraph = false
                                        Prefs.layoutMode = Prefs.LAYOUT_MINI
                                        Prefs.hudStyle = Prefs.STYLE_MINIMAL
                                        Prefs.updateIntervalMs = 1000L
                                        Prefs.showHudGraph = false
                                        pushOverlayUpdate()
                                        Toast.makeText(context, str.ultraLightToast, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.35f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = activeAppTheme.bgDark.copy(alpha = 0.65f)
                                    )
                                ) {
                                    Text(str.ultraLightPreset, color = activeAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            CyberCard {
                                val recBadge = when {
                                    isRecording -> String.format(Locale.US, "REC %02d:%02d", recElapsedSec / 60, recElapsedSec % 60)
                                    else -> "READY"
                                }
                                SectionTitle(
                                    title = str.sessionBenchmark,
                                    badge = if (isRecording) recBadge else str.statusReady,
                                    accent = if (isRecording) CrimsonAccent else activeAccent,
                                    iconType = "record"
                                )
                                if (!isRecording && benchmarkHistory.isEmpty()) {
                                    Text(
                                        text = str.recordDesc,
                                        color = TextSecondary,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                                Button(
                                    onClick = {
                                        if (isRecording) {
                                            val summary = TelemetryHub.stopRecording()
                                            isRecording = false
                                            benchmarkHistory = TelemetryHub.loadHistory()
                                            if (summary != null) {
                                                uiScope.launch {
                                                    latestComparison = withContext(Dispatchers.IO) {
                                                        runCatching { FramePulseV110Bridge(context).latestComparison() }.getOrNull()
                                                    }
                                                }
                                            }
                                        } else {
                                            TelemetryHub.startRecording()
                                            isRecording = true
                                        }
                                        pushOverlayUpdate()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecording) CrimsonAccent else activeAppTheme.surfaceElevated
                                    )
                                ) {
                                    Text(
                                        text = if (isRecording) str.stopRecordBtn else str.startRecordBtn,
                                        color = if (isRecording) contrastOn(CrimsonAccent) else TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp
                                    )
                                }

                                val latestRes = benchmarkHistory.firstOrNull()
                                if (latestRes != null) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MetricStatBox("AVG FPS", String.format(Locale.US, "%.1f", latestRes.avgFps), activeAccent, Modifier.weight(1f))
                                        MetricStatBox("1% LOW", "${latestRes.onePercentLowFps}", TextPrimary, Modifier.weight(1f))
                                        MetricStatBox("MIN/MAX", "${latestRes.minFps}/${latestRes.maxFps}", TextPrimary, Modifier.weight(1f))
                                        MetricStatBox(
                                            "PEAK °C",
                                            String.format(Locale.US, "%.1f°", latestRes.peakTempC),
                                            if (latestRes.peakTempC >= 42f) CrimsonAccent else TextPrimary,
                                            Modifier.weight(1f)
                                        )
                                    }

                                    val sessionSamples = TelemetryHub.lastSessionSamples.ifEmpty { fpsHistory }
                                    val sessionFrameTimes = TelemetryHub.lastSessionFrameTimesMs
                                    val adv = remember(latestRes, sessionSamples.size, sessionFrameTimes.size) {
                                        BenchmarkExporter.computeMetrics(latestRes, sessionSamples, sessionFrameTimes)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val stabilityWord = AppStrings.pick(
                                        en = "Stability",
                                        id = "Stabilitas",
                                        ja = "安定度",
                                        es = "Estabilidad",
                                        pt = "Estabilidade",
                                        langPref = langPref
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Frametime: %.1f ms • Stutter: %dx • %s: %d%%",
                                            adv.avgFrameTimeMs,
                                            adv.stutterCount,
                                            stabilityWord,
                                            adv.stabilityPercent
                                        ),
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    if (latestComparison != null) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "Δ ${FramePulseSessionInsights.formatComparisonHeadline(latestComparison, resolvedLang)}",
                                            color = EmeraldNeon,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val summary = String.format(
                                                Locale.US,
                                                "FramePulse Benchmark • Avg %.1f FPS | 1%% Low %d FPS | Peak %.1f°C (%ds %s)",
                                                latestRes.avgFps,
                                                latestRes.onePercentLowFps,
                                                latestRes.peakTempC,
                                                latestRes.durationSec,
                                                latestRes.sourceLabel
                                            )
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("FramePulse Benchmark", summary))
                                            Toast.makeText(
                                                context,
                                                AppStrings.pick(
                                                    en = "Benchmark summary copied",
                                                    id = "Ringkasan benchmark disalin",
                                                    ja = "ベンチマーク概要をコピーしました",
                                                    es = "Resumen de benchmark copiado",
                                                    pt = "Resumo do benchmark copiado"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                    ) {
                                        Text(
                                            AppStrings.pick(
                                                en = "Copy Benchmark Summary",
                                                id = "Salin Ringkasan Benchmark",
                                                ja = "ベンチマーク概要をコピー",
                                                es = "Copiar resumen de benchmark",
                                                pt = "Copiar resumo do benchmark"
                                            ),
                                            color = activeAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            enabled = !isExportingBenchmark,
                                            onClick = {
                                                isExportingBenchmark = true
                                                uiScope.launch {
                                                    val samplesSnap = TelemetryHub.lastSessionSamples.ifEmpty { TelemetryHub.getFpsHistorySnapshot() }
                                                    val path = withContext(Dispatchers.IO) {
                                                        BenchmarkExporter.exportCsv(context, latestRes, samplesSnap)
                                                    }
                                                    isExportingBenchmark = false
                                                    val msg = if (path != null) {
                                                        AppStrings.pick(
                                                            en = "CSV saved: $path",
                                                            id = "CSV tersimpan: $path",
                                                            ja = "CSVを保存しました: $path",
                                                            es = "CSV guardado: $path",
                                                            pt = "CSV salvo: $path"
                                                        )
                                                    } else {
                                                        AppStrings.pick(
                                                            en = "Failed to save CSV",
                                                            id = "Gagal menyimpan CSV",
                                                            ja = "CSVの保存に失敗しました",
                                                            es = "Error al guardar CSV",
                                                            pt = "Falha ao salvar CSV"
                                                        )
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                        ) {
                                            Text(
                                                AppStrings.pick(
                                                    en = "Export CSV",
                                                    id = "Ekspor CSV",
                                                    ja = "CSV出力",
                                                    es = "Exportar CSV",
                                                    pt = "Exportar CSV"
                                                ),
                                                color = TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        OutlinedButton(
                                            enabled = !isExportingBenchmark,
                                            onClick = {
                                                isExportingBenchmark = true
                                                uiScope.launch {
                                                    val samplesSnap = TelemetryHub.lastSessionSamples.ifEmpty { TelemetryHub.getFpsHistorySnapshot() }
                                                    val path = withContext(Dispatchers.IO) {
                                                        BenchmarkExporter.exportPngCard(context, latestRes, samplesSnap)
                                                    }
                                                    isExportingBenchmark = false
                                                    val msg = if (path != null) {
                                                        AppStrings.pick(
                                                            en = "PNG Card saved to Gallery",
                                                            id = "Card PNG tersimpan di Galeri",
                                                            ja = "PNGカードをギャラリーに保存しました",
                                                            es = "Tarjeta PNG guardada en Galería",
                                                            pt = "Cartão PNG salvo na Galeria"
                                                        )
                                                    } else {
                                                        AppStrings.pick(
                                                            en = "Failed to create PNG Card",
                                                            id = "Gagal membuat Card PNG",
                                                            ja = "PNGカードの作成に失敗しました",
                                                            es = "Error al crear tarjeta PNG",
                                                            pt = "Falha ao criar cartão PNG"
                                                        )
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                        ) {
                                            Text(
                                                AppStrings.pick(
                                                    en = "Save PNG Card",
                                                    id = "Simpan Card PNG",
                                                    ja = "PNGカード保存",
                                                    es = "Guardar tarjeta PNG",
                                                    pt = "Salvar cartão PNG"
                                                ),
                                                color = activeAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                if (benchmarkHistory.size > 1) {
                                    Spacer(Modifier.height(12.dp))
                                    HorizontalDivider(color = activeAppTheme.borderSubtle)
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${str.sessionHistory} (${benchmarkHistory.size})", color = TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(role = Role.Button) {
                                                    TelemetryHub.clearHistory()
                                                    benchmarkHistory = emptyList()
                                                    latestComparison = null
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = str.clearAll,
                                                color = CrimsonAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    benchmarkHistory.take(4).forEach { s ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${s.timestamp} (${s.durationSec}s • ${s.sourceLabel})",
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = String.format(Locale.US, "AVG %.1f | 1%% %d", s.avgFps, s.onePercentLowFps),
                                                color = TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        }

                        if (monitorSubTab == 0) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CyberCard(modifier = Modifier.weight(1f), fillHeight = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MiniVectorIcon("cpu", activeAccent, Modifier.size(14.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("CPU & GPU", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text(
                                            String.format(Locale.US, "%.2f GHz", telemetry.cpuMaxGhz),
                                            color = TextMuted,
                                            fontSize = 9.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "${telemetry.cpuLoadPercent}%",
                                        color = TextPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "GPU ${telemetry.gpuLoadPercent?.let { "$it%" } ?: "N/A"}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Spacer(Modifier.height(8.dp))
                                    SmoothMetricBar(
                                        progress = (telemetry.cpuLoadPercent / 100f).coerceIn(0f, 1f),
                                        color = activeAccent,
                                        height = 5.dp
                                    )
                                }
                                CyberCard(modifier = Modifier.weight(1f), fillHeight = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MiniVectorIcon("temp", activeAccent, Modifier.size(14.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                str.thermalLabel,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        val isThrottling = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && telemetry.thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
                                        Text(
                                            if (isThrottling) str.statusWarm else "${telemetry.batteryPercent}%",
                                            color = if (isThrottling) CrimsonAccent else TextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    val tempTextCol = when {
                                        telemetry.batteryTempC >= 42f -> CrimsonAccent
                                        telemetry.batteryTempC >= 38f -> AmberVolt
                                        else -> TextPrimary
                                    }
                                    val tempBarCol = when {
                                        telemetry.batteryTempC >= 42f -> CrimsonAccent
                                        telemetry.batteryTempC >= 38f -> AmberVolt
                                        else -> activeAccent
                                    }
                                    Text(
                                        text = String.format(Locale.US, "%.1f °C", telemetry.batteryTempC),
                                        color = tempTextCol,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%s%.1f W • %d mA", if (telemetry.isCharging) "+" else "-", telemetry.powerWatts, telemetry.currentMa),
                                        color = if (telemetry.isCharging) EmeraldNeon else TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Spacer(Modifier.height(8.dp))
                                    SmoothMetricBar(
                                        progress = ((telemetry.batteryTempC - 25f) / 25f).coerceIn(0f, 1f),
                                        color = tempBarCol,
                                        height = 5.dp
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CyberCard(modifier = Modifier.weight(1f), fillHeight = true) {
                                    val ramRatio = if (telemetry.ramTotalGb > 0f) (telemetry.ramUsedGb / telemetry.ramTotalGb).coerceIn(0f, 1f) else 0f
                                    val ramFreeGb = (telemetry.ramTotalGb - telemetry.ramUsedGb).coerceAtLeast(0f)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MiniVectorIcon("ram", activeAccent, Modifier.size(14.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(str.memoryLabel, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text(
                                            "${(ramRatio * 100).roundToInt()}%",
                                            color = TextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f / %.1f GB", telemetry.ramUsedGb, telemetry.ramTotalGb),
                                        color = TextPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f %s", ramFreeGb, str.freeGbSuffix),
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Spacer(Modifier.height(8.dp))
                                    SmoothMetricBar(
                                        progress = ramRatio,
                                        color = if (ramRatio >= 0.88f) AmberVolt else activeAccent,
                                        height = 5.dp
                                    )
                                }
                                CyberCard(modifier = Modifier.weight(1f), fillHeight = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MiniVectorIcon("net", activeAccent, Modifier.size(14.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(str.networkLabel, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        val pingStatus = when {
                                            telemetry.pingMs < 0 -> "--"
                                            telemetry.pingMs <= 60 -> str.pingGood
                                            telemetry.pingMs <= 120 -> str.pingFair
                                            else -> str.pingHigh
                                        }
                                        val pingColor = when {
                                            telemetry.pingMs < 0 -> TextSecondary
                                            telemetry.pingMs <= 60 -> EmeraldNeon
                                            telemetry.pingMs <= 120 -> AmberVolt
                                            else -> CrimsonAccent
                                        }
                                        Text(
                                            pingStatus,
                                            color = pingColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = if (telemetry.pingMs >= 0) "Ping ${telemetry.pingMs} ms" else "Ping -- ms",
                                        color = TextPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "↓ ${telemetry.netDownKbps.toInt()} • ↑ ${telemetry.netUpKbps.toInt()} KB/s",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (telemetry.jitterMs >= 0) "Jitter ${telemetry.jitterMs} ms" else "Jitter -- ms",
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        item {
                            val caps = CapabilityEngine.inspect(
                                context = context,
                                telemetry = telemetry,
                                shizukuBinderOverride = shizukuBinderAlive,
                                shizukuGrantedOverride = shizukuConnected
                            )
                            CapabilityStatusCard(
                                caps = caps,
                                accent = activeAccent,
                                str = str,
                                onOpenSetup = { selectedTab = 3 }
                            )
                        }
                        }

                        if (monitorSubTab == 2 && telemetry.cores.isNotEmpty()) {
                            item {
                                CyberCard {
                                    SectionTitle(str.cpuMatrix, "${telemetry.cores.size} ${str.coresUnit}", activeAccent, iconType = "cpu")
                                    telemetry.cores.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            pair.forEach { core ->
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "Core ${core.coreIndex} • ${if (core.isBigCore) str.coreBig else str.coreEff}",
                                                            color = if (core.isBigCore) TextPrimary else TextSecondary,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = if (core.isBigCore) FontWeight.SemiBold else FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = "${core.curMhz} MHz",
                                                            color = TextSecondary,
                                                            fontSize = 10.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            style = TextStyle(fontFeatureSettings = "tnum")
                                                        )
                                                    }
                                                    Spacer(Modifier.height(4.dp))
                                                    SmoothMetricBar(
                                                        progress = (core.loadPercent / 100f).coerceIn(0f, 1f),
                                                        color = if (core.isBigCore) activeAccent else activeAccent.copy(alpha = 0.52f),
                                                        height = 4.5.dp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        gamesTabItems(
                            isId = isId,
                            accent = activeAccent,
                            shizukuReady = shizukuConnected,
                            overlayGranted = overlayGranted,
                            str = str,
                            onRequestNotif = onRequestNotif,
                            onSessionChanged = { serviceRunning = OverlayService.isRunning }
                        )
                    }

                    1 -> {
                        item {
                            val hudAccentPreview = when (themeMode) {
                                Prefs.THEME_EMERALD -> EmeraldNeon
                                Prefs.THEME_CRIMSON -> CrimsonAccent
                                Prefs.THEME_AMBER -> AmberVolt
                                Prefs.THEME_VIOLET -> VioletHyper
                                else -> CyberCyan
                            }
                            CyberCard(borderColor = activeAccent.copy(alpha = 0.5f), accentGlow = activeAccent) {
                                SectionTitle(str.liveHudPreview, "$hudStyle • $layoutMode", activeAccent)
                                HudLivePreviewBox(
                                    telemetry = telemetry,
                                    fpsHistory = fpsHistory,
                                    layoutMode = layoutMode,
                                    hudStyle = hudStyle,
                                    fontStyle = fontStyle,
                                    accent = hudAccentPreview,
                                    bgAlpha = bgAlpha,
                                    textSizeSp = textSizeSp,
                                    showHudGraph = showHudGraph,
                                    sFps = sFps,
                                    sFrameTime = sFrameTime,
                                    sCpu = sCpu,
                                    sClock = sClock,
                                    sGpu = sGpu,
                                    sRam = sRam,
                                    sTemp = sTemp,
                                    sBatt = sBatt,
                                    sWatt = sWatt,
                                    sNet = sNet,
                                    sPing = sPing,
                                    maxScaleFps = effectiveGraphMax
                                )
                            }
                        }

                        item {
                            CyberCard {
                                SectionTitle(str.styleFontTheme)
                                Text(str.overlayBoxStyle, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf(
                                        Prefs.STYLE_GLASS to "Glass",
                                        Prefs.STYLE_PILL to "Pill",
                                        Prefs.STYLE_DECK to "Deck",
                                        Prefs.STYLE_MINIMAL to "Min"
                                    ).forEach { (key, label) ->
                                        PillChip(
                                            label = label,
                                            selected = hudStyle == key,
                                            accent = activeAccent,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            hudStyle = key
                                            Prefs.hudStyle = key
                                            pushOverlayUpdate()
                                        }
                                    }
                                }

                                Spacer(Modifier.height(11.dp))
                                Text(str.hudFontLabel, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf(
                                        Prefs.FONT_SPORT to "Sport",
                                        Prefs.FONT_MONO_BOLD to "Mono",
                                        Prefs.FONT_CLEAN to "Clean",
                                        Prefs.FONT_TECH to "Tech"
                                    ).forEach { (key, label) ->
                                        PillChip(
                                            label = label,
                                            selected = fontStyle == key,
                                            accent = activeAccent,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            fontStyle = key
                                            Prefs.fontStyle = key
                                            pushOverlayUpdate()
                                        }
                                    }
                                }

                                Spacer(Modifier.height(11.dp))
                                Text(str.dataLayoutLabel, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        Prefs.LAYOUT_HORIZONTAL to str.layoutHorizontal,
                                        Prefs.LAYOUT_VERTICAL to str.layoutVertical,
                                        Prefs.LAYOUT_MINI to str.layoutMini
                                    ).forEach { (key, label) ->
                                        PillChip(
                                            label = label,
                                            selected = layoutMode == key,
                                            accent = activeAccent,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            layoutMode = key
                                            Prefs.layoutMode = key
                                            pushOverlayUpdate()
                                        }
                                    }
                                }

                                Spacer(Modifier.height(11.dp))
                                Text(str.accentThemeLabel, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf(
                                        Triple(Prefs.THEME_CYBER, "Cyber", CyberCyan),
                                        Triple(Prefs.THEME_EMERALD, "Neon", EmeraldNeon),
                                        Triple(Prefs.THEME_CRIMSON, "Fury", CrimsonAccent)
                                    ).forEach { (key, label, col) ->
                                        PillChip(
                                            label = label,
                                            selected = themeMode == key,
                                            accent = col,
                                            swatchColor = col,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            themeMode = key
                                            Prefs.themeMode = key
                                            pushOverlayUpdate()
                                        }
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf(
                                        Triple(Prefs.THEME_AMBER, "Volt Amber", AmberVolt),
                                        Triple(Prefs.THEME_VIOLET, "Hyper Violet", VioletHyper)
                                    ).forEach { (key, label, col) ->
                                        PillChip(
                                            label = label,
                                            selected = themeMode == key,
                                            accent = col,
                                            swatchColor = col,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            themeMode = key
                                            Prefs.themeMode = key
                                            pushOverlayUpdate()
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            CyberCard {
                                SectionTitle(str.opacityScaleControl)
                                val pct = ((bgAlpha / 255f) * 100).roundToInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(str.bgOpacity, color = TextSecondary, fontSize = 12.sp)
                                    Text("$pct%", color = activeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = bgAlpha.toFloat(),
                                    onValueChange = {
                                        bgAlpha = it.roundToInt()
                                        Prefs.bgAlpha = bgAlpha
                                        pushOverlayUpdate()
                                    },
                                    valueRange = 0f..255f,
                                    colors = SliderDefaults.colors(thumbColor = activeAccent, activeTrackColor = activeAccent)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(str.hudFontSize, color = TextSecondary, fontSize = 12.sp)
                                    Text(String.format(Locale.US, "%.1f sp", textSizeSp), color = activeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = textSizeSp,
                                    onValueChange = {
                                        textSizeSp = (it * 2f).roundToInt() / 2f
                                        Prefs.textSizeSp = textSizeSp
                                        pushOverlayUpdate()
                                    },
                                    valueRange = 8f..16f,
                                    colors = SliderDefaults.colors(thumbColor = activeAccent, activeTrackColor = activeAccent)
                                )

                                Spacer(Modifier.height(6.dp))
                                Text(str.updateSpeed, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        250L to "0.25s",
                                        500L to "0.5s",
                                        1000L to "1.0s"
                                    ).forEach { (ms, lbl) ->
                                        PillChip(
                                            label = lbl,
                                            selected = intervalMs == ms,
                                            accent = activeAccent,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            intervalMs = ms
                                            Prefs.updateIntervalMs = ms
                                            pushOverlayUpdate()
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text(str.graphMaxScale, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                val deviceHighGraphCap = remember {
                                    GameLauncher.supportedRefreshRates(context)
                                        .filter { it in 121..240 }
                                        .maxOrNull()
                                }
                                val graphScaleOptions = buildList<Pair<Int, String>> {
                                    add(0 to "Auto")
                                    add(60 to "60")
                                    add(90 to "90")
                                    add(120 to "120")
                                    if (deviceHighGraphCap != null) {
                                        add(deviceHighGraphCap to "$deviceHighGraphCap")
                                    }
                                    if (graphMaxFps > 0 && this.none { it.first == graphMaxFps }) {
                                        add(graphMaxFps to "$graphMaxFps")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    graphScaleOptions.forEach { (cap, lbl) ->
                                        PillChip(
                                            label = lbl,
                                            selected = graphMaxFps == cap,
                                            accent = activeAccent,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            graphMaxFps = cap
                                            Prefs.graphMaxFps = cap
                                            pushOverlayUpdate()
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                ToggleRow(str.hudGraphToggle, showHudGraph, activeAccent) {
                                    showHudGraph = it
                                    Prefs.showHudGraph = it
                                    pushOverlayUpdate()
                                }
                                ToggleRow(str.snapToEdgeToggle, snapToEdge, activeAccent) {
                                    snapToEdge = it
                                    Prefs.snapToEdge = it
                                    pushOverlayUpdate()
                                }
                                ToggleRow(str.lockTouchToggle, touchLocked, activeAccent) {
                                    if (!OverlayService.isRunning) {
                                        Toast.makeText(context, str.startHudBeforeLock, Toast.LENGTH_SHORT).show()
                                    } else if (OverlayService.isTouchLocked != it) {
                                        onRequestNotif()
                                        context.startService(Intent(context, OverlayService::class.java).apply {
                                            action = OverlayService.ACTION_TOGGLE_LOCK
                                        })
                                        touchLocked = it
                                    }
                                }
                            }
                        }

                        item {
                            fun isPosNear(tx: Float, ty: Float): Boolean =
                                abs(posFx - tx) <= 0.06f && abs(posFy - ty) <= 0.06f

                            fun applyPreset(fx: Float, fy: Float) {
                                posFx = fx
                                posFy = fy
                                Prefs.setPosFraction(isLandscapeConfig, fx, fy)
                                pushOverlayUpdate()
                            }
                            val posBadge = "${if (isLandscapeConfig) "LANDSCAPE" else "PORTRAIT"} • ${(posFx * 100).roundToInt()}%, ${(posFy * 100).roundToInt()}%"
                            CyberCard {
                                SectionTitle(str.screenPosPreset, posBadge, activeAccent)
                                Text(
                                    AppStrings.pick(
                                        en = "Drag the HUD anywhere on screen. Portrait & Landscape positions are saved separately.",
                                        id = "Geser HUD ke titik mana pun di layar. Posisi Portrait & Landscape disimpan terpisah.",
                                        ja = "HUDは画面上のどこへでも移動可能。縦画面と横画面の位置は個別に保存されます。",
                                        es = "Arrastra el HUD a cualquier punto. Las posiciones vertical y horizontal se guardan por separado.",
                                        pt = "Arraste o HUD para qualquer lugar. As posições retrato e paisagem são salvas separadamente."
                                    ),
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PillChip(str.posTopLeft, isPosNear(0f, 0f), activeAccent, modifier = Modifier.weight(1f)) { applyPreset(0f, 0f) }
                                    PillChip(str.posTopCenter, isPosNear(0.5f, 0f), activeAccent, modifier = Modifier.weight(1f)) { applyPreset(0.5f, 0f) }
                                    PillChip(str.posTopRight, isPosNear(1f, 0f), activeAccent, modifier = Modifier.weight(1f)) { applyPreset(1f, 0f) }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PillChip(
                                        AppStrings.pick(
                                            en = "Center",
                                            id = "Tengah",
                                            ja = "中央",
                                            es = "Centro",
                                            pt = "Centro"
                                        ),
                                        isPosNear(0.5f, 0.5f),
                                        activeAccent,
                                        modifier = Modifier.weight(1f)
                                    ) { applyPreset(0.5f, 0.5f) }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PillChip(str.posBotLeft, isPosNear(0f, 1f), activeAccent, modifier = Modifier.weight(1f)) { applyPreset(0f, 1f) }
                                    PillChip(str.posBotCenter, isPosNear(0.5f, 1f), activeAccent, modifier = Modifier.weight(1f)) { applyPreset(0.5f, 1f) }
                                    PillChip(str.posBotRight, isPosNear(1f, 1f), activeAccent, modifier = Modifier.weight(1f)) { applyPreset(1f, 1f) }
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        Prefs.resetHudPosition()
                                        posFx = Prefs.getPosFractionX(isLandscapeConfig)
                                        posFy = Prefs.getPosFractionY(isLandscapeConfig)
                                        pushOverlayUpdate()
                                        Toast.makeText(
                                            context,
                                            AppStrings.pick(
                                                en = "HUD position reset to default",
                                                id = "Posisi HUD direset ke default",
                                                ja = "HUD位置を初期位置に戻しました",
                                                es = "Posición del HUD restablecida",
                                                pt = "Posição do HUD redefinida"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                ) {
                                    Text(
                                        str.resetHudPosBtn,
                                        color = AmberVolt,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            val isEsportsPreset = sFps && !sFrameTime && !sCpu && !sClock && !sGpu && !sRam && sTemp && !sBatt && !sWatt && !sNet && sPing
                            val isBenchmarkPreset = sFps && sFrameTime && sCpu && !sClock && sGpu && !sRam && sTemp && !sBatt && sWatt && !sNet && !sPing
                            val isFullPreset = sFps && sFrameTime && sCpu && sClock && sGpu && sRam && sTemp && sBatt && sWatt && sNet && sPing
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                Text(str.sensorQuickPreset, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PillChip(
                                        AppStrings.pick("Esports", "Esports", "eスポーツ", "Esports", "Esports"),
                                        isEsportsPreset,
                                        activeAccent,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        sFps = true; sFrameTime = false; sCpu = false; sClock = false
                                        sGpu = false; sRam = false; sTemp = true; sBatt = false; sWatt = false; sNet = false; sPing = true
                                        Prefs.showFps = true; Prefs.showFrameTime = false; Prefs.showCpu = false; Prefs.showClock = false
                                        Prefs.showGpu = false; Prefs.showRam = false; Prefs.showTemp = true; Prefs.showBatteryPct = false
                                        Prefs.showWatt = false; Prefs.showNet = false; Prefs.showPing = true
                                        pushOverlayUpdate()
                                    }
                                    PillChip(
                                        AppStrings.pick("Benchmark", "Benchmark", "ベンチマーク", "Benchmark", "Benchmark"),
                                        isBenchmarkPreset,
                                        activeAccent,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        sFps = true; sFrameTime = true; sCpu = true; sClock = false
                                        sGpu = true; sRam = false; sTemp = true; sBatt = false; sWatt = true; sNet = false; sPing = false
                                        Prefs.showFps = true; Prefs.showFrameTime = true; Prefs.showCpu = true; Prefs.showClock = false
                                        Prefs.showGpu = true; Prefs.showRam = false; Prefs.showTemp = true; Prefs.showBatteryPct = false
                                        Prefs.showWatt = true; Prefs.showNet = false; Prefs.showPing = false
                                        pushOverlayUpdate()
                                    }
                                    PillChip(
                                        AppStrings.pick("Full Telemetry", "Telemetri Penuh", "全センサー", "Telemetría total", "Telemetria total"),
                                        isFullPreset,
                                        activeAccent,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        sFps = true; sFrameTime = true; sCpu = true; sClock = true
                                        sGpu = true; sRam = true; sTemp = true; sBatt = true; sWatt = true; sNet = true; sPing = true
                                        Prefs.showFps = true; Prefs.showFrameTime = true; Prefs.showCpu = true; Prefs.showClock = true
                                        Prefs.showGpu = true; Prefs.showRam = true; Prefs.showTemp = true; Prefs.showBatteryPct = true
                                        Prefs.showWatt = true; Prefs.showNet = true; Prefs.showPing = true
                                        pushOverlayUpdate()
                                    }
                                }
                            }
                        }

                        item {
                            CyberCard {
                                SectionTitle(str.sensorFramePerf, iconType = "pulse", accent = activeAccent)
                                SensorToggleRow(
                                    AppStrings.pick("FPS (Frames Per Second)", "FPS (Frame Per Detik)", "FPS (フレーム毎秒)", "FPS (Cuadros por segundo)", "FPS (Quadros por segundo)"),
                                    "${telemetry.fps} FPS",
                                    when { telemetry.fps >= 50 -> EmeraldNeon; telemetry.fps >= 30 -> AmberVolt; else -> CrimsonAccent },
                                    sFps,
                                    activeAccent
                                ) {
                                    sFps = it; Prefs.showFps = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("Frame Time & 1% Low", "Frame Time & 1% Low", "フレーム時間 & 1% Low", "Tiempo de cuadro y 1% Low", "Tempo de quadro e 1% Low"),
                                    String.format(Locale.US, "%.1f ms", telemetry.frameTimeMs),
                                    TextPrimary,
                                    sFrameTime,
                                    activeAccent
                                ) {
                                    sFrameTime = it; Prefs.showFrameTime = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("CPU Total Load", "Beban Total CPU", "CPU総負荷", "Carga total de CPU", "Carga total da CPU"),
                                    "${telemetry.cpuLoadPercent}% (${telemetry.cpuSource})",
                                    TextPrimary,
                                    sCpu,
                                    activeAccent
                                ) {
                                    sCpu = it; Prefs.showCpu = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("CPU Peak Clock", "Frekuensi Puncak CPU", "CPU最大クロック", "Frecuencia máxima CPU", "Frequência máxima da CPU"),
                                    String.format(Locale.US, "%.2f GHz", telemetry.cpuMaxGhz),
                                    TextPrimary,
                                    sClock,
                                    activeAccent
                                ) {
                                    sClock = it; Prefs.showClock = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("GPU Load", "Beban GPU", "GPU負荷", "Carga de GPU", "Carga da GPU"),
                                    telemetry.gpuLoadPercent?.let { "$it%" } ?: "N/A",
                                    TextPrimary,
                                    sGpu,
                                    activeAccent
                                ) {
                                    sGpu = it; Prefs.showGpu = it; pushOverlayUpdate()
                                }
                            }
                        }

                        item {
                            CyberCard {
                                SectionTitle(str.sensorMemBattNet, iconType = "temp", accent = activeAccent)
                                SensorToggleRow(
                                    AppStrings.pick("RAM Usage", "Pemakaian RAM", "RAM使用量", "Uso de RAM", "Uso de RAM"),
                                    String.format(Locale.US, "%.1f GB", telemetry.ramUsedGb),
                                    TextPrimary,
                                    sRam,
                                    activeAccent
                                ) {
                                    sRam = it; Prefs.showRam = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("Battery Temp", "Suhu Baterai", "バッテリー温度", "Temp. de batería", "Temp. da bateria"),
                                    String.format(Locale.US, "%.1f °C", telemetry.batteryTempC),
                                    when { telemetry.batteryTempC >= 42f -> CrimsonAccent; telemetry.batteryTempC >= 38f -> AmberVolt; else -> EmeraldNeon },
                                    sTemp,
                                    activeAccent
                                ) {
                                    sTemp = it; Prefs.showTemp = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("Battery Level", "Level Baterai", "バッテリー残量", "Nivel de batería", "Nível da bateria"),
                                    "${telemetry.batteryPercent}%",
                                    TextPrimary,
                                    sBatt,
                                    activeAccent
                                ) {
                                    sBatt = it; Prefs.showBatteryPct = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("Power Draw", "Konsumsi Daya", "消費電力", "Consumo de energía", "Consumo de energia"),
                                    String.format(Locale.US, "%s%.1f W", if (telemetry.isCharging) "+" else "-", telemetry.powerWatts),
                                    if (telemetry.isCharging) EmeraldNeon else TextPrimary,
                                    sWatt,
                                    activeAccent
                                ) {
                                    sWatt = it; Prefs.showWatt = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("Network Speed", "Kecepatan Jaringan", "通信速度", "Velocidad de red", "Velocidade da rede"),
                                    "↓ ${telemetry.netDownKbps.toInt()} KB/s",
                                    TextPrimary,
                                    sNet,
                                    activeAccent
                                ) {
                                    sNet = it; Prefs.showNet = it; pushOverlayUpdate()
                                }
                                SensorToggleRow(
                                    AppStrings.pick("Ping & Jitter (ms)", "Ping & Jitter (ms)", "Ping & ジッター (ms)", "Ping y Jitter (ms)", "Ping e Jitter (ms)"),
                                    if (telemetry.pingMs >= 0) "${telemetry.pingMs} ms ± ${telemetry.jitterMs.coerceAtLeast(0)}" else "-- ms",
                                    when {
                                        telemetry.pingMs < 0 -> TextSecondary
                                        telemetry.pingMs <= 60 -> EmeraldNeon
                                        telemetry.pingMs <= 120 -> AmberVolt
                                        else -> CrimsonAccent
                                    },
                                    sPing, activeAccent
                                ) {
                                    sPing = it; Prefs.showPing = it; pushOverlayUpdate()
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            SegmentedSubTabBar(
                                tabs = listOf(str.subSystem, str.subAppearance),
                                selectedIndex = setupSubTab,
                                accent = activeAccent,
                                onSelect = { setupSubTab = it }
                            )
                        }

                        if (setupSubTab == 1) {
                        item {
                            AppIconPickerCard(str = str, accent = activeAccent)
                        }

                        item {
                            val statusBadge = if (globalOwnerFlag) "OWNER" else str.proPriceBadge
                            CyberCard {
                                SectionTitle(str.proTitle, statusBadge, activeAccent, iconType = "bolt")
                                Text(
                                    text = str.proSubtitle,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.5.sp
                                )
                                val linkedMail = Prefs.linkedGoogleEmail
                                if (linkedMail.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${str.proGoogleConnected}: $linkedMail",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(SupportConfig.TAKO_SUPPORT_URL))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = str.proManageBtn,
                                        color = activeAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        }

                        if (setupSubTab == 0) {
                        item {
                            CyberCard {
                                SectionTitle(str.setupOverlayTitle, if (overlayGranted) str.badgeActive else str.badgeRequired, if (overlayGranted) EmeraldNeon else AmberVolt)
                                Text(text = str.setupOverlayDesc, color = TextSecondary, fontSize = 12.sp)
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = activeAppTheme.surfaceElevated)
                                ) {
                                    Text(if (overlayGranted) str.setupOverlayActive else str.setupOverlayOpen, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            CyberCard {
                                SectionTitle(str.setupShizukuTitle, if (shizukuConnected) str.badgeConnected else str.badgeOptional, if (shizukuConnected) EmeraldNeon else activeAccent)
                                Text(text = str.setupShizukuDesc, color = TextSecondary, fontSize = 12.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusDotPill(
                                        label = if (shizukuBinderAlive) str.shizukuBinderOk else str.shizukuBinderOff,
                                        color = if (shizukuBinderAlive) EmeraldNeon else TextSecondary
                                    )
                                    StatusDotPill(
                                        label = if (shizukuConnected) str.shizukuPermOk else str.shizukuPermNeeded,
                                        color = if (shizukuConnected) EmeraldNeon else AmberVolt
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                        if (prompt == null) {
                                            shizukuConnected = true
                                            Toast.makeText(context, str.setupShizukuConnected, Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, prompt, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (shizukuConnected) activeAppTheme.surfaceElevated else activeAppTheme.accent
                                    )
                                ) {
                                    Text(
                                        text = if (shizukuConnected) str.setupShizukuConnected else str.setupShizukuConnect,
                                        color = if (shizukuConnected) EmeraldNeon else contrastOn(activeAppTheme.accent),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        item {
                            CyberCard {
                                SectionTitle(str.widgetCardTitle, "1x1 - 4x2", activeAccent, iconType = "device")
                                Text(text = str.widgetCardDesc, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.5.sp)
                                Spacer(Modifier.height(10.dp))
                                var selectedWidgetStyle by remember { mutableIntStateOf(Prefs.widgetStyle) }
                                Text(text = str.widgetStyleLabel, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                SegmentedSubTabBar(
                                    tabs = listOf(str.widgetStyleGlass, str.widgetStyleDark, str.widgetStyleLight),
                                    selectedIndex = selectedWidgetStyle,
                                    accent = activeAccent,
                                    onSelect = { styleIdx ->
                                        selectedWidgetStyle = styleIdx
                                        Prefs.widgetStyle = styleIdx
                                        FramePulseWidgetProvider.refreshAll(context)
                                    }
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val pinned = FramePulseWidgetProvider.requestPinWidget(context)
                                        Toast.makeText(
                                            context,
                                            if (pinned) str.widgetPinSent else str.widgetPinUnsupported,
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = activeAppTheme.accent)
                                ) {
                                    Text(
                                        text = str.widgetPinBtn,
                                        color = contrastOn(activeAppTheme.accent),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(activeAppTheme.surfaceElevated.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                MiniVectorIcon("info", activeAccent, Modifier.padding(top = 2.dp).size(16.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(str.setupTileTitle, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(2.dp))
                                    Text(text = str.setupTileDesc, color = TextSecondary, fontSize = 11.5.sp, lineHeight = 15.5.sp)
                                }
                            }
                        }
                        }

                        if (setupSubTab == 1) {
                        item {
                            CyberCard {
                                SectionTitle(str.setupLangTitle, resolvedLang.uppercase(Locale.US), activeAccent)
                                Text(text = str.setupLangDesc, color = TextSecondary, fontSize = 12.sp)
                                Spacer(Modifier.height(10.dp))

                                AppStrings.supportedLanguages.chunked(3).forEachIndexed { rowIdx, rowItems ->
                                    if (rowIdx > 0) Spacer(Modifier.height(7.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        rowItems.forEach { (code, label) ->
                                            PillChip(
                                                label = label,
                                                selected = langPref == code,
                                                accent = activeAccent,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                langPref = code
                                                Prefs.appLanguage = code
                                                pushOverlayUpdate()
                                                FramePulseWidgetProvider.refreshAll(context)
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        val next = !autoShowGames
                                        autoShowGames = next
                                        Prefs.autoShowHudInGames = next
                                        val msg = when {
                                            next && !shizukuConnected -> AppStrings.pick(
                                                en = "Auto-Show ON (connect Shizuku so foreground game detection works)",
                                                id = "Auto-Show aktif (hubungkan Shizuku agar deteksi game bekerja)",
                                                ja = "自動表示 ON (ゲーム検出のためShizukuを接続してください)",
                                                es = "Auto-mostrar ACTIVO (conecta Shizuku para detectar juegos)",
                                                pt = "Auto-exibir ATIVO (conecte o Shizuku para detectar jogos)"
                                            )
                                            next -> AppStrings.pick(
                                                en = "Auto-Show ON: HUD hides outside games",
                                                id = "Auto-Show aktif: HUD otomatis sembunyi di luar game",
                                                ja = "自動表示 ON: ゲーム外ではHUDを非表示にします",
                                                es = "Auto-mostrar ACTIVO: el HUD se oculta fuera de juegos",
                                                pt = "Auto-exibir ATIVO: o HUD fica oculto fora de jogos"
                                            )
                                            else -> AppStrings.pick(
                                                en = "Auto-Show OFF: HUD always visible",
                                                id = "Auto-Show nonaktif: HUD selalu tampil",
                                                ja = "自動表示 OFF: HUDを常に表示します",
                                                es = "Auto-mostrar INACTIVO: HUD siempre visible",
                                                pt = "Auto-exibir INATIVO: HUD sempre visível"
                                            )
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                ) {
                                    Text(
                                        text = if (autoShowGames) {
                                            AppStrings.pick(
                                                en = "Game-Only Auto-Show HUD: ON",
                                                id = "Auto-Show HUD Khusus Game: AKTIF",
                                                ja = "ゲーム中のみHUD自動表示: ON",
                                                es = "HUD automático solo en juegos: ACTIVO",
                                                pt = "HUD automático só em jogos: ATIVO"
                                            )
                                        } else {
                                            AppStrings.pick(
                                                en = "Game-Only Auto-Show HUD: OFF",
                                                id = "Auto-Show HUD Khusus Game: NONAKTIF",
                                                ja = "ゲーム中のみHUD自動表示: OFF",
                                                es = "HUD automático solo en juegos: INACTIVO",
                                                pt = "HUD automático só em jogos: INATIVO"
                                            )
                                        },
                                        color = if (autoShowGames) activeAccent else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showWelcome = true },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                    ) {
                                        Text(
                                            str.welcomeGuideBtn,
                                            color = activeAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            Prefs.resetHudPosition()
                                            posFx = Prefs.getPosFractionX(isLandscapeConfig)
                                            posFy = Prefs.getPosFractionY(isLandscapeConfig)
                                            pushOverlayUpdate()
                                            Toast.makeText(
                                                context,
                                                AppStrings.pick(
                                                    en = "HUD position reset to default",
                                                    id = "Posisi HUD direset ke default",
                                                    ja = "HUD位置を初期位置に戻しました",
                                                    es = "Posición del HUD restablecida",
                                                    pt = "Posição do HUD redefinida"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                    ) {
                                        Text(
                                            str.resetHudPosBtn,
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        if (!isCheckingUpdate) {
                                            isCheckingUpdate = true
                                            updateCheckScope.launch {
                                                val found = UpdateChecker.checkLatest(context, ignoreSkipped = true)
                                                isCheckingUpdate = false
                                                if (found != null) {
                                                    availableUpdate = found
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        str.upToDateToast,
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                ) {
                                    Text(
                                        text = if (isCheckingUpdate) str.checkingUpdatesBtn else str.checkUpdatesBtn,
                                        color = activeAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        }

                        if (setupSubTab == 0) {
                        item {
                            CyberCard(
                                borderColor = if (shizukuConnected) activeAccent.copy(alpha = 0.45f) else Color.Unspecified,
                                accentGlow = null
                            ) {
                                SectionTitle(
                                    title = AppStrings.pick(
                                        en = "Shizuku Tweaks (Non-Root)",
                                        id = "Shizuku Tweaks (Non-Root)",
                                        ja = "Shizuku 調整 (非Root)",
                                        es = "Ajustes Shizuku (sin Root)",
                                        pt = "Ajustes Shizuku (sem Root)"
                                    ),
                                    badge = if (shizukuConnected) "READY" else "SHIZUKU OFF",
                                    accent = if (shizukuConnected) EmeraldNeon else AmberVolt,
                                    iconType = "bolt"
                                )

                                ToggleRow(
                                    label = AppStrings.pick(
                                        en = "HUD Thermal Warning (>=42°C)",
                                        id = "Thermal Warning HUD (>=42°C)",
                                        ja = "HUD 高温警告 (>=42°C)",
                                        es = "Alerta térmica en HUD (>=42°C)",
                                        pt = "Alerta térmico no HUD (>=42°C)"
                                    ),
                                    checked = thermalWarn,
                                    accent = activeAccent
                                ) { enabled ->
                                    thermalWarn = enabled
                                    Prefs.thermalWarningEnabled = enabled
                                    Toast.makeText(
                                        context,
                                        if (enabled) {
                                            AppStrings.pick(
                                                en = "Thermal Warning (>=42°C) ON",
                                                id = "Thermal Warning (>=42°C) AKTIF",
                                                ja = "高温警告 (>=42°C) ON",
                                                es = "Alerta térmica (>=42°C) ACTIVA",
                                                pt = "Alerta térmico (>=42°C) ATIVO"
                                            )
                                        } else {
                                            AppStrings.pick(
                                                en = "Thermal Warning OFF",
                                                id = "Thermal Warning NONAKTIF",
                                                ja = "高温警告 OFF",
                                                es = "Alerta térmica INACTIVA",
                                                pt = "Alerta térmico INATIVO"
                                            )
                                        },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }

                                ToggleRow(
                                    label = AppStrings.pick(
                                        en = "Gaming Visual (Blur OFF / 0.5x)",
                                        id = "Gaming Visual (Blur OFF / 0.5x)",
                                        ja = "ゲーミング表示 (ぼかしOFF / 0.5x)",
                                        es = "Visual gaming (sin desenfoque / 0.5x)",
                                        pt = "Visual gaming (sem desfoque / 0.5x)"
                                    ),
                                    checked = visualMode,
                                    accent = activeAccent
                                ) { next ->
                                    val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                    if (prompt != null) {
                                        Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                        return@ToggleRow
                                    }
                                    uiScope.launch {
                                        val msg = withContext(Dispatchers.IO) { ShizukuPerformanceTweaks.setGamingVisualMode(next) }
                                        visualMode = Prefs.gamingVisualMode
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Text(
                                    AppStrings.pick(
                                        en = "Refresh Rate Lock (via Shizuku)",
                                        id = "Kunci Refresh Rate (via Shizuku)",
                                        ja = "リフレッシュレート固定 (Shizuku経由)",
                                        es = "Fijar tasa de refresco (vía Shizuku)",
                                        pt = "Fixar taxa de atualização (via Shizuku)"
                                    ),
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                val supportedLockRates = remember {
                                    val detected = GameLauncher.supportedRefreshRates(context)
                                        .filter { it in 60..240 }
                                        .distinct()
                                        .sorted()
                                    detected.ifEmpty { listOf(60, 90, 120) }
                                }
                                val lockHzChoices = buildList {
                                    add(0 to "Auto")
                                    val merged = if (lockedHz > 0 && lockedHz !in supportedLockRates) {
                                        (supportedLockRates + lockedHz).sorted()
                                    } else {
                                        supportedLockRates
                                    }
                                    merged.forEach { hz -> add(hz to "${hz}Hz") }
                                }
                                lockHzChoices.chunked(4).forEachIndexed { rowIdx, rowChoices ->
                                    if (rowIdx > 0) Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        rowChoices.forEach { (hz, lbl) ->
                                            PillChip(
                                                label = lbl,
                                                selected = lockedHz == hz,
                                                accent = activeAccent,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                                if (prompt != null) {
                                                    Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                                    return@PillChip
                                                }
                                                uiScope.launch {
                                                    val msg = withContext(Dispatchers.IO) { ShizukuPerformanceTweaks.applyRefreshRateLock(hz) }
                                                    lockedHz = Prefs.lockedRefreshRateHz
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                            if (prompt != null) {
                                                Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                                return@OutlinedButton
                                            }
                                            uiScope.launch {
                                                val msg = withContext(Dispatchers.IO) {
                                                    ShizukuPerformanceTweaks.applySmartStandbyBucket(Prefs.lastGamePackage)
                                                }
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                    ) {
                                        Text(
                                            AppStrings.pick(
                                                en = "Smart Standby",
                                                id = "Smart Standby",
                                                ja = "スマート待機",
                                                es = "Smart Standby",
                                                pt = "Smart Standby"
                                            ),
                                            color = activeAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        enabled = !isCompilingArt,
                                        onClick = {
                                            val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                            if (prompt != null) {
                                                Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                                return@OutlinedButton
                                            }
                                            val targetPkg = GameBooster.resolveTargetGamePackage()
                                            if (targetPkg.isBlank() || targetPkg == "com.shin.framepulse") {
                                                Toast.makeText(
                                                    context,
                                                    AppStrings.pick(
                                                        en = "Open your game once first so its package is detected",
                                                        id = "Buka game dulu sekali agar package terdeteksi",
                                                        ja = "パッケージ検出のため一度ゲームを起動してください",
                                                        es = "Abre tu juego una vez primero para detectar su paquete",
                                                        pt = "Abra o jogo uma vez primeiro para detectar o pacote"
                                                    ),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                return@OutlinedButton
                                            }
                                            isCompilingArt = true
                                            Toast.makeText(
                                                context,
                                                AppStrings.pick(
                                                    en = "Running Deep ART Compile...",
                                                    id = "Menjalankan Deep ART Compile...",
                                                    ja = "Deep ART コンパイルを実行中...",
                                                    es = "Ejecutando compilación Deep ART...",
                                                    pt = "Executando compilação Deep ART..."
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            uiScope.launch {
                                                val msg = withContext(Dispatchers.IO) {
                                                    ShizukuPerformanceTweaks.runDeepArtCompileAndTrim(targetPkg)
                                                }
                                                isCompilingArt = false
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                    ) {
                                        Text(
                                            if (isCompilingArt) {
                                                AppStrings.pick("Compiling...", "Mengompilasi...", "コンパイル中...", "Compilando...", "Compilando...")
                                            } else {
                                                AppStrings.pick("Deep ART Game", "Deep ART Game", "Deep ART 最適化", "Deep ART Juego", "Deep ART Jogo")
                                            },
                                            color = activeAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(Modifier.height(7.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            hapticView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                            if (prompt != null) {
                                                Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                            } else {
                                                uiScope.launch {
                                                    val msg = withContext(Dispatchers.IO) { ShizukuPerformanceTweaks.resetAllTweaks() }
                                                    visualMode = Prefs.gamingVisualMode
                                                    lockedHz = Prefs.lockedRefreshRateHz
                                                    turboFixedPerf = Prefs.turboFixedPerf
                                                    fixedPerfLive = GameBooster.isFixedPerfActive
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                    ) {
                                        Text(
                                            AppStrings.pick(
                                                en = "Reset Tweaks",
                                                id = "Pulihkan Tweak",
                                                ja = "調整をリセット",
                                                es = "Restaurar ajustes",
                                                pt = "Restaurar ajustes"
                                            ),
                                            color = AmberVolt,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            hapticView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            Toast.makeText(context, ShizukuPerformanceTweaks.openShizuku(context), Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        border = BorderStroke(1.dp, activeAppTheme.borderSubtle)
                                    ) {
                                        Text(
                                            AppStrings.pick(
                                                en = "Open Shizuku",
                                                id = "Buka Shizuku",
                                                ja = "Shizukuを開く",
                                                es = "Abrir Shizuku",
                                                pt = "Abrir Shizuku"
                                            ),
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        }

                        if (setupSubTab == 1) {
                        item {
                            CyberCard {
                                SectionTitle(
                                    str.setupDiagTitle,
                                    if (lastCrashLog.isBlank()) str.badgeClean else str.badgeHasLog,
                                    if (lastCrashLog.isBlank()) EmeraldNeon else CrimsonAccent
                                )
                                Text(
                                    text = "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${telemetry.displayRefreshHz}Hz • ${Runtime.getRuntime().availableProcessors()} Cores",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        uiScope.launch {
                                            val report = withContext(Dispatchers.IO) {
                                                val diagMon = SystemMonitor(context)
                                                try {
                                                    diagMon.dumpSurfaceFlingerDiagnostics()
                                                } catch (t: Throwable) {
                                                    "Error: ${t.message}"
                                                } finally {
                                                    diagMon.stop()
                                                }
                                            }
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("FramePulse SF Info", report))
                                            Toast.makeText(context, str.sfDebugCopied, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = activeAppTheme.surfaceElevated)
                                ) {
                                    Text(str.copySfDebug, color = TextPrimary, fontSize = 12.sp)
                                }
                                if (lastCrashLog.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = lastCrashLog.lines().take(5).joinToString("\n"),
                                        color = Color(0xFFFCA5A5),
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("FramePulse Crash", lastCrashLog))
                                                Toast.makeText(context, str.copyLog, Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = activeAccent)
                                        ) {
                                            Text(str.copyLog, color = contrastOn(activeAccent), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = {
                                                Prefs.lastCrashLog = ""
                                                lastCrashLog = ""
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = activeAppTheme.surfaceElevated)
                                        ) {
                                            Text(str.clearLog, color = TextPrimary, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) {
                                        hapticView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        showWhatsNew = true
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "FramePulse v$currentAppVersion • Android ${Build.VERSION.RELEASE} • ${str.tapWhatsNew}",
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        }
                    }
                }
            }
            }
        }
    }
    }
}

@Composable
fun ProSupporterDialog(
    str: AppLocaleStrings,
    isOwner: Boolean,
    accent: Color,
    onPresetApplied: () -> Unit = {},
    onDismiss: () -> Unit,
    onOwnerChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val theme = LocalAppTheme.current
    val isIndonesian = AppStrings.resolveLangCode() == "id"

    var linkedEmail by remember { mutableStateOf(Prefs.linkedGoogleEmail) }
    var showPresetDialog by remember { mutableStateOf(false) }
    var showLeaderboardDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val googlePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim().orEmpty()
            if (picked.isNotBlank()) {
                linkedEmail = picked.lowercase(Locale.US)
                Prefs.linkedGoogleEmail = linkedEmail
                val ownerNow = SupportConfig.isOwnerEmail(linkedEmail)
                onOwnerChanged(ownerNow)
                Toast.makeText(
                    context,
                    if (ownerNow) {
                        if (isIndonesian) "Owner Access aktif" else "Owner Access active"
                    } else {
                        str.proKeySuccess
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun launchGooglePicker() {
        try {
            val intent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null
            )
            googlePickerLauncher.launch(intent)
        } catch (_: Throwable) {
            Toast.makeText(
                context,
                if (isIndonesian) "Google Account Picker tidak tersedia di perangkat ini"
                else "Google Account Picker unavailable on this device",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
            Toast.makeText(
                context,
                if (isIndonesian) "Gagal membuka browser" else "Unable to open browser",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FramePulseLogoMark(accent = AmberVolt, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(str.proTitle, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(2.dp))
                        StatusDotPill(
                            label = if (isOwner) "OWNER" else str.proActiveStatus,
                            color = if (isOwner) AmberVolt else EmeraldNeon
                        )
                    }
                }

                Spacer(Modifier.height(9.dp))
                Text(str.proSubtitle, color = TextSecondary, fontSize = 11.8.sp, lineHeight = 16.5.sp)

                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.bgDark.copy(alpha = 0.82f))
                        .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                        .padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    str.proFeatureList.forEach { feat ->
                        Text(feat, color = TextPrimary, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        Toast.makeText(context, str.proTakoEmailCopied, Toast.LENGTH_SHORT).show()
                        openUrl(SupportConfig.TAKO_SUPPORT_URL)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberVolt)
                ) {
                    Text(
                        text = str.proManageBtn,
                        color = contrastOn(AmberVolt),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }

                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.bgDark.copy(alpha = 0.82f))
                        .border(
                            1.dp,
                            if (linkedEmail.isNotBlank()) EmeraldNeon.copy(alpha = 0.45f) else accent.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(10.dp)
                ) {
                    if (linkedEmail.isBlank()) {
                        Column {
                            Text(str.proGoogleHint, color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { launchGooglePicker() },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Text(str.proConnectGoogle, color = accent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(str.proGoogleConnected, color = EmeraldNeon, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = linkedEmail,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            PillChip(
                                label = str.proSwitchGoogle,
                                selected = false,
                                accent = accent,
                                onClick = { launchGooglePicker() }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showPresetDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, theme.borderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = theme.surfaceElevated)
                    ) {
                        Text(
                            if (isIndonesian) "Preset Game" else "Game Presets",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { showLeaderboardDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, theme.borderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = theme.surfaceElevated)
                    ) {
                        Text(
                            "Leaderboard",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, theme.borderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = theme.surfaceElevated)
                    ) {
                        Text(
                            "About",
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showLeaderboardDialog) {
                    val ownerNow = SupportConfig.isOwnerEmail(linkedEmail)
                    LeaderboardDialog(
                        email = linkedEmail,
                        isOwner = ownerNow,
                        onDismiss = { showLeaderboardDialog = false }
                    )
                }
                if (showAboutDialog) {
                    AboutAppDialog(
                        isOwner = SupportConfig.isOwnerEmail(linkedEmail),
                        onDismiss = { showAboutDialog = false }
                    )
                }
                if (showPresetDialog) {
                    GamePresetDialog(
                        onApplied = onPresetApplied,
                        onDismiss = { showPresetDialog = false }
                    )
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.surfaceElevated)
                ) {
                    Text(str.proCloseBtn, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
fun MetricStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(theme.surfaceElevated)
            .border(1.dp, theme.borderSubtle, RoundedCornerShape(11.dp))
            .padding(vertical = 9.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Spacer(Modifier.height(2.dp))
        Text(label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = LocalAppTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f, fill = false))
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = contrastOn(accent),
                checkedTrackColor = accent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = theme.surfaceElevated,
                uncheckedBorderColor = theme.borderSubtle
            )
        )
    }
}

@Composable
fun SensorToggleRow(
    label: String,
    liveValue: String,
    valueColor: Color,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = LocalAppTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(valueColor.copy(alpha = 0.12f))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = liveValue,
                    color = valueColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = contrastOn(accent),
                checkedTrackColor = accent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = theme.surfaceElevated,
                uncheckedBorderColor = theme.borderSubtle
            )
        )
    }
}
