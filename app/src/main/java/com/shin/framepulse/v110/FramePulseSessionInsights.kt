package com.shin.framepulse.v110

import com.shin.framepulse.AppStrings
import com.shin.framepulse.benchmark.BenchmarkComparison
import com.shin.framepulse.benchmark.BenchmarkSessionRecord
import kotlin.math.roundToInt

object FramePulseSessionInsights {

    fun formatComparisonHeadline(
        comparison: BenchmarkComparison?,
        langCode: String = AppStrings.resolveLangCode()
    ): String {
        if (comparison == null) {
            return when (langCode) {
                "id" -> "Belum ada sesi pembanding untuk selisih metrik."
                "ja" -> "比較用の記録がまだありません（2回以上記録してください）。"
                "es" -> "Graba al menos 2 sesiones para comparar Δ FPS y temperatura."
                "pt" -> "Grave pelo menos 2 sessões para comparar Δ FPS e temperatura."
                else -> "Record at least 2 sessions to compare Δ FPS & thermal shifts."
            }
        }
        val lowDelta = comparison.deltaLow1PercentFps
        val tempDelta = comparison.deltaPeakTempC
        val signLow = if (lowDelta >= 0f) "+" else ""
        val signTemp = if (tempDelta >= 0f) "+" else ""
        val lowNote = when (langCode) {
            "id" -> when {
                lowDelta >= 2.0f -> "1% Low naik (+${fmt1(lowDelta)} FPS)"
                lowDelta <= -2.0f -> "1% Low turun (${fmt1(lowDelta)} FPS)"
                else -> "1% Low stabil ($signLow${fmt1(lowDelta)} FPS)"
            }
            "ja" -> when {
                lowDelta >= 2.0f -> "1% Low 上昇 (+${fmt1(lowDelta)} FPS)"
                lowDelta <= -2.0f -> "1% Low 低下 (${fmt1(lowDelta)} FPS)"
                else -> "1% Low 安定 ($signLow${fmt1(lowDelta)} FPS)"
            }
            "es" -> when {
                lowDelta >= 2.0f -> "1% Low subió (+${fmt1(lowDelta)} FPS)"
                lowDelta <= -2.0f -> "1% Low bajó (${fmt1(lowDelta)} FPS)"
                else -> "1% Low estable ($signLow${fmt1(lowDelta)} FPS)"
            }
            "pt" -> when {
                lowDelta >= 2.0f -> "1% Low subiu (+${fmt1(lowDelta)} FPS)"
                lowDelta <= -2.0f -> "1% Low caiu (${fmt1(lowDelta)} FPS)"
                else -> "1% Low estável ($signLow${fmt1(lowDelta)} FPS)"
            }
            else -> when {
                lowDelta >= 2.0f -> "1% Low up (+${fmt1(lowDelta)} FPS)"
                lowDelta <= -2.0f -> "1% Low down (${fmt1(lowDelta)} FPS)"
                else -> "1% Low steady ($signLow${fmt1(lowDelta)} FPS)"
            }
        }
        val tempNote = when (langCode) {
            "id" -> when {
                tempDelta <= -1.5f -> "suhu lebih adem (${fmt1(tempDelta)}°C)"
                tempDelta >= 1.5f -> "suhu puncak naik (+${fmt1(tempDelta)}°C)"
                else -> "suhu stabil ($signTemp${fmt1(tempDelta)}°C)"
            }
            "ja" -> when {
                tempDelta <= -1.5f -> "ピーク温度低下 (${fmt1(tempDelta)}°C)"
                tempDelta >= 1.5f -> "ピーク温度上昇 (+${fmt1(tempDelta)}°C)"
                else -> "温度安定 ($signTemp${fmt1(tempDelta)}°C)"
            }
            "es" -> when {
                tempDelta <= -1.5f -> "pico más frío (${fmt1(tempDelta)}°C)"
                tempDelta >= 1.5f -> "pico más cálido (+${fmt1(tempDelta)}°C)"
                else -> "temp estable ($signTemp${fmt1(tempDelta)}°C)"
            }
            "pt" -> when {
                tempDelta <= -1.5f -> "pico mais frio (${fmt1(tempDelta)}°C)"
                tempDelta >= 1.5f -> "pico mais quente (+${fmt1(tempDelta)}°C)"
                else -> "temp estável ($signTemp${fmt1(tempDelta)}°C)"
            }
            else -> when {
                tempDelta <= -1.5f -> "cooler peak (${fmt1(tempDelta)}°C)"
                tempDelta >= 1.5f -> "warmer peak (+${fmt1(tempDelta)}°C)"
                else -> "steady temp ($signTemp${fmt1(tempDelta)}°C)"
            }
        }
        return "$lowNote • $tempNote"
    }

    fun buildShareableSessionReport(
        record: BenchmarkSessionRecord,
        comparison: BenchmarkComparison?
    ): String = buildString {
        appendLine("FramePulse Benchmark: ${record.gameOrLabel}")
        appendLine("Avg FPS: ${fmt1(record.avgFps)} | 1% Low: ${fmt1(record.low1PercentFps)} | Peak: ${fmt1(record.peakTempC)}°C (${record.durationSec}s)")
        appendLine("Thermal Throttle: ${if (record.thermalThrottleDetected) "Detected" else "None"} | Source: ${if (record.verified) "SF" else "STD"}")
        if (comparison != null) {
            appendLine("Delta: ${comparison.summaryText()}")
        }
    }.trim()

    private fun fmt1(value: Float): String {
        if (!value.isFinite()) return "0.0"
        return ((value * 10f).roundToInt() / 10f).toString()
    }
}
