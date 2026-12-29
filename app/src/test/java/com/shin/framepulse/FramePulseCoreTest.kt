package com.shin.framepulse

import com.shin.framepulse.benchmark.BenchmarkComparison
import com.shin.framepulse.benchmark.BenchmarkSessionRecord
import com.shin.framepulse.hud.HudDensityMode
import com.shin.framepulse.v110.FramePulseSessionInsights
import com.shin.framepulse.v110.HudRuntimeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FramePulseCoreTest {

    @Test
    fun sanitizePackage_acceptsValidAndroidPackages_andRejectsShellInjection() {
        assertEquals("com.shin.framepulse", ShizukuShell.sanitizePackage("  com.shin.framepulse  "))
        assertEquals("com.riotgames.valorant.mobile", ShizukuShell.sanitizePackage("com.riotgames.valorant.mobile"))
        assertEquals("com.levelinfinite.sgameGlobal", ShizukuShell.sanitizePackage("com.levelinfinite.sgameGlobal"))

        assertEquals("", ShizukuShell.sanitizePackage(null))
        assertEquals("", ShizukuShell.sanitizePackage(""))
        assertEquals("", ShizukuShell.sanitizePackage("singleword"))
        assertEquals("", ShizukuShell.sanitizePackage("1com.invalid.start"))
        assertEquals("", ShizukuShell.sanitizePackage("com.game; rm -rf /"))
        assertEquals("", ShizukuShell.sanitizePackage("com.game' && id"))
        assertEquals("", ShizukuShell.sanitizePackage("com.game\$(whoami)"))
        assertEquals("", ShizukuShell.sanitizePackage("com." + "a".repeat(130)))
    }

    @Test
    fun gameProfileEngine_presetsAreSanitizedAndKeepNativeResolution() {
        assertTrue(GameProfileEngine.presets.isNotEmpty())
        for (preset in GameProfileEngine.presets) {
            assertEquals("disable", preset.downscale)
            assertTrue(preset.targetFps in 30..144)
            for (pkg in preset.packages) {
                assertEquals(pkg, ShizukuShell.sanitizePackage(pkg))
            }
        }

        val injected = GamePreset(
            id = "bad",
            name = "Injected",
            packages = listOf("com.valid.game", "com.bad; reboot"),
            downscale = "0.75",
            targetFps = 90,
            gameMode = "performance",
            summaryId = "",
            summaryEn = ""
        )
        val applyScript = GameProfileEngine.buildApplyScript(injected)
        assertTrue(applyScript.contains("'com.valid.game'"))
        assertFalse(applyScript.contains("reboot"))
        assertTrue(applyScript.contains("--downscale disable"))
        assertFalse(
            "Preset apply script must not mutate global animation scales before checking package presence",
            applyScript.contains("settings put global")
        )
        val resetScript = GameProfileEngine.buildResetScript(injected)
        assertFalse(resetScript.contains("settings put global"))
    }

    @Test
    fun animationScaleHelpers_preserveReducedMotionAndSanitizeRestoreCommands() {
        assertEquals("0.0", ShizukuPerformanceTweaks.targetFastScale("0.0"))
        assertEquals("0", ShizukuPerformanceTweaks.targetFastScale("0"))
        assertEquals("0.25", ShizukuPerformanceTweaks.targetFastScale("0.25"))
        assertEquals("0.5", ShizukuPerformanceTweaks.targetFastScale("1.0"))
        assertEquals("0.5", ShizukuPerformanceTweaks.targetFastScale("1.5"))
        assertEquals("0.5", ShizukuPerformanceTweaks.targetFastScale("null"))

        assertEquals(
            "settings put global animator_duration_scale 0.0",
            ShizukuPerformanceTweaks.buildRestoreSettingCmd("animator_duration_scale", "0.0", "1.0")
        )
        assertEquals(
            "settings delete global animator_duration_scale >/dev/null 2>&1; true",
            ShizukuPerformanceTweaks.buildRestoreSettingCmd("animator_duration_scale", "null", "1.0")
        )
        assertEquals(
            "settings put global animator_duration_scale 1.0",
            ShizukuPerformanceTweaks.buildRestoreSettingCmd("animator_duration_scale", "1.0; id", "1.0")
        )
    }

    @Test
    fun leaderboardProofV2_bindsClientKeyAndTimestampDeterministically() {
        val keyA = "a".repeat(64)
        val keyB = "b".repeat(64)
        val p1 = computeLeaderboardProofV2(keyA, 1735450000000L, "User@Example.com", "Pixel 8", "MLBB", 90, 84, 38, 60, "SF")
        val p2 = computeLeaderboardProofV2(keyA, 1735450000000L, "user@example.com", "Pixel 8", "MLBB", 90, 84, 38, 60, "SF")
        val pDiffKey = computeLeaderboardProofV2(keyB, 1735450000000L, "user@example.com", "Pixel 8", "MLBB", 90, 84, 38, 60, "SF")
        val pDiffTs = computeLeaderboardProofV2(keyA, 1735450000001L, "user@example.com", "Pixel 8", "MLBB", 90, 84, 38, 60, "SF")
        assertEquals(64, p1.length)
        assertEquals(p1, p2)
        assertFalse(p1 == pDiffKey)
        assertFalse(p1 == pDiffTs)
    }

    @Test
    fun updateChecker_comparesSemVerAndPreReleasesAccurately() {
        assertTrue(UpdateChecker.isNewerVersion("1.4.2", "1.4.1"))
        assertTrue(UpdateChecker.isNewerVersion("1.5.0", "1.4.9"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewerVersion("1.4.1", "1.4.1-beta.1"))
        assertTrue(UpdateChecker.isNewerVersion("1.4.1-beta.2", "1.4.1-beta.1"))
        assertTrue(UpdateChecker.isNewerVersion("1.4.1-beta.10", "1.4.1-beta.2"))

        assertFalse(UpdateChecker.isNewerVersion("1.4.1", "1.4.1"))
        assertFalse(UpdateChecker.isNewerVersion("1.4.1+114", "1.4.1"))
        assertFalse(UpdateChecker.isNewerVersion("1.4.1-beta.1", "1.4.1"))
        assertFalse(UpdateChecker.isNewerVersion("1.4.0", "1.4.1"))

        val cleaned = UpdateChecker.cleanMarkdown("## Added\n- **Fast** `HUD` toggle")
        assertEquals("Added\n• Fast HUD toggle", cleaned)
    }

    @Test
    fun supportConfig_enforcesHttpsEndpointsAndRejectsRandomOwnerEmails() {
        assertTrue(SupportConfig.CLOUD_API_BASE.startsWith("https://"))
        assertTrue(SupportConfig.TAKO_SUPPORT_URL.startsWith("https://"))
        assertFalse(SupportConfig.isOwnerEmail(""))
        assertFalse(SupportConfig.isOwnerEmail("   "))
        assertFalse(SupportConfig.isOwnerEmail("random.player@example.com"))
    }

    @Test
    fun sessionInsights_andBenchmarkComparison_formatAndClampSafely() {
        val compactCfg = HudRuntimeConfig(
            activeGame = "Valorant Mobile",
            densityMode = HudDensityMode.COMPACT,
            opacityPercent = 10,
            show1PercentLow = true,
            showPeakTemp = false,
            showRecordButton = true
        )
        val compactLines = FramePulseSessionInsights.buildHudLines(
            config = compactCfg,
            liveFps = 89.64f,
            low1PercentFps = 81.22f,
            tempC = 38.4f,
            isRecording = true,
            elapsedSec = 22
        )
        assertEquals("89.6 FPS • REC 22s", compactLines.primaryFpsLabel)
        assertEquals("1%L 81.2", compactLines.secondaryLine)
        assertNull(compactLines.thermalLine)
        assertEquals(0.3f, compactLines.alpha, 0.0001f)

        val baseline = BenchmarkSessionRecord(
            sessionId = "s1",
            timestampMs = 1_000L,
            gameOrLabel = "Valorant Mobile",
            durationSec = 60,
            avgFps = 84.0f,
            low1PercentFps = 75.0f,
            peakTempC = 40.5f,
            thermalThrottleDetected = false,
            verified = true
        )
        val current = baseline.copy(
            sessionId = "s2",
            timestampMs = 2_000L,
            avgFps = 89.5f,
            low1PercentFps = 80.0f,
            peakTempC = 39.0f
        )
        val cmp = BenchmarkComparison(
            current = current,
            baseline = baseline,
            deltaAvgFps = current.avgFps - baseline.avgFps,
            deltaLow1PercentFps = current.low1PercentFps - baseline.low1PercentFps,
            deltaPeakTempC = current.peakTempC - baseline.peakTempC
        )
        val report = FramePulseSessionInsights.buildShareableSessionReport(current, cmp)
        assertTrue(report.contains("FramePulse Benchmark: Valorant Mobile"))
        assertTrue(report.contains("Avg +5.5 FPS"))
        assertTrue(report.contains("1% Low +5.0 FPS"))
        assertTrue(report.contains("Peak Temp -1.5°C"))
    }
}
