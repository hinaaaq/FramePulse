package com.shin.framepulse

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.roundToInt

class FramePulseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context.applicationContext, appWidgetManager, widgetId, null)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidget(context.applicationContext, appWidgetManager, appWidgetId, null)
    }

    // System AppWidget broadcasts only; interactive button PendingIntents target non-exported FramePulseWidgetActionReceiver.
    companion object {
        const val ACTION_TOGGLE_HUD = "com.shin.framepulse.widget.ACTION_TOGGLE_HUD"
        const val ACTION_REFRESH = "com.shin.framepulse.widget.ACTION_REFRESH"

        fun refreshAll(context: Context, overrideRunning: Boolean? = null) {
            val appCtx = context.applicationContext
            val mgr = AppWidgetManager.getInstance(appCtx) ?: return
            val cn = ComponentName(appCtx, FramePulseWidgetProvider::class.java)
            val ids = runCatching { mgr.getAppWidgetIds(cn) }.getOrDefault(intArrayOf())
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateSingleWidget(appCtx, mgr, id, overrideRunning)
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            val appCtx = context.applicationContext
            val mgr = AppWidgetManager.getInstance(appCtx) ?: return false
            if (!mgr.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(appCtx, FramePulseWidgetProvider::class.java)
            val previewViews = buildWidgetViews(appCtx, R.layout.widget_framepulse_medium, null)
            val extras = Bundle().apply {
                putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewViews)
            }
            return runCatching { mgr.requestPinAppWidget(provider, extras, null) }.getOrDefault(false)
        }

        private fun updateSingleWidget(
            context: Context,
            mgr: AppWidgetManager,
            widgetId: Int,
            overrideRunning: Boolean?
        ) {
            val opts = runCatching { mgr.getAppWidgetOptions(widgetId) }.getOrNull()
            val minW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160) ?: 160
            val minH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140) ?: 140

            // 5-tier responsive layout selection calibrated for One UI / Pixel / Xiaomi grids
            val layoutId = when {
                minW < 125 && minH < 138 -> R.layout.widget_framepulse_mini
                minW < 125 -> R.layout.widget_framepulse_tall
                minH < 130 -> R.layout.widget_framepulse_bar
                minW < 240 -> R.layout.widget_framepulse_medium
                else -> R.layout.widget_framepulse
            }

            val views = buildWidgetViews(context, layoutId, overrideRunning)
            mgr.updateAppWidget(widgetId, views)
        }

        private fun buildWidgetViews(
            context: Context,
            layoutId: Int,
            overrideRunning: Boolean?
        ): RemoteViews {
            Prefs.init(context)
            val str = AppStrings.forLang()
            val style = Prefs.widgetStyle // 0 = Liquid Glass, 1 = Slate Dark, 2 = Frosted Light
            val views = RemoteViews(context.packageName, layoutId)
            val running = overrideRunning ?: OverlayService.isRunning
            val latest = TelemetryHub.latest

            val hz = runCatching {
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate?.roundToInt() ?: 60
            }.getOrDefault(60)
            val fpsVal = if (running && latest.fps > 0) "${latest.fps}" else "$hz"
            val fpsUnit = if (running && latest.fps > 0) "FPS" else "Hz"
            val fpsCombined = "$fpsVal $fpsUnit"

            val tempC = runCatching {
                val batt = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val raw = batt?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
                if (raw > 0) raw / 10f else latest.batteryTempC
            }.getOrDefault(latest.batteryTempC)
            val tempText = if (tempC > 0f) String.format(Locale.US, "%.1f°C", tempC) else "--"
            val tempCompact = if (tempC > 0f) String.format(Locale.US, "%.0f°C", tempC) else "--"

            val ramPct = runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val mi = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(mi)
                if (mi.totalMem > 0L) {
                    (((mi.totalMem - mi.availMem).toFloat() / mi.totalMem.toFloat()) * 100f)
                        .roundToInt()
                        .coerceIn(0, 100)
                } else 0
            }.getOrDefault(0)
            val ramText = if (ramPct > 0) "$ramPct%" else "--"

            // Dynamic theme resources for Liquid Glass / Slate Dark / Frosted Light
            val rootBgRes = when (style) {
                0 -> R.drawable.widget_bg_glass
                2 -> R.drawable.widget_bg_light
                else -> R.drawable.widget_bg
            }
            val pillBgRes = when (style) {
                0 -> R.drawable.widget_pill_glass
                2 -> R.drawable.widget_pill_light
                else -> R.drawable.widget_pill_bg
            }
            val btnHudBgRes = when {
                style == 0 && running -> R.drawable.widget_btn_active_glass
                style == 0 -> R.drawable.widget_btn_primary_glass
                running -> R.drawable.widget_btn_active
                else -> R.drawable.widget_btn_primary
            }
            val btnSecondaryBgRes = when (style) {
                0 -> R.drawable.widget_btn_secondary_glass
                2 -> R.drawable.widget_btn_secondary_light
                else -> R.drawable.widget_btn_secondary
            }

            val primaryTextColor = if (style == 2) Color.parseColor("#0F172A") else Color.parseColor("#F8FAFC")
            val secondaryTextColor = if (style == 2) Color.parseColor("#334155") else Color.parseColor("#CBD5E1")
            val mutedTextColor = if (style == 2) Color.parseColor("#475569") else Color.parseColor("#94A3B8")
            val statusColor = when {
                running && style == 2 -> Color.parseColor("#047857")
                running -> Color.parseColor("#34D399")
                style == 2 -> Color.parseColor("#1D4ED8")
                else -> Color.parseColor("#60A5FA")
            }

            views.setInt(R.id.widget_root, "setBackgroundResource", rootBgRes)
            views.setImageViewResource(
                R.id.widget_dot,
                if (running) R.drawable.widget_dot_active else R.drawable.widget_dot_idle
            )
            views.setInt(R.id.widget_btn_hud, "setBackgroundResource", btnHudBgRes)

            val compactStop = AppStrings.pick(en = "Stop", id = "Henti", ja = "停止", es = "Parar", pt = "Parar")
            when (layoutId) {
                R.layout.widget_framepulse_mini -> {
                    views.setTextViewText(R.id.widget_fps_value, fpsCombined)
                    views.setTextColor(R.id.widget_fps_value, primaryTextColor)
                    views.setTextViewText(R.id.widget_btn_hud, if (running) compactStop else "HUD")
                }
                R.layout.widget_framepulse_tall -> {
                    views.setTextViewText(R.id.widget_fps_value, fpsVal)
                    views.setTextColor(R.id.widget_fps_value, primaryTextColor)
                    views.setTextViewText(R.id.widget_fps_label, fpsUnit)
                    views.setTextColor(R.id.widget_fps_label, mutedTextColor)
                    views.setTextViewText(R.id.widget_temp_value, tempCompact)
                    views.setTextColor(R.id.widget_temp_value, secondaryTextColor)
                    views.setTextViewText(R.id.widget_btn_hud, if (running) compactStop else "HUD")
                }
                R.layout.widget_framepulse_bar -> {
                    views.setTextViewText(R.id.widget_fps_value, fpsCombined)
                    views.setTextColor(R.id.widget_fps_value, primaryTextColor)
                    views.setTextViewText(R.id.widget_sub_metrics, "$tempText • RAM $ramText")
                    views.setTextColor(R.id.widget_sub_metrics, secondaryTextColor)
                    views.setTextViewText(R.id.widget_btn_hud, if (running) str.stopHud else str.startHud)
                }
                R.layout.widget_framepulse_medium -> {
                    views.setTextColor(R.id.widget_title, primaryTextColor)
                    views.setTextViewText(R.id.widget_status, if (running) str.statusActive else str.statusReady)
                    views.setTextColor(R.id.widget_status, statusColor)
                    views.setTextViewText(R.id.widget_fps_value, fpsCombined)
                    views.setTextColor(R.id.widget_fps_value, primaryTextColor)
                    views.setTextViewText(R.id.widget_sub_metrics, "$tempText • RAM $ramText")
                    views.setTextColor(R.id.widget_sub_metrics, secondaryTextColor)
                    views.setProgressBar(R.id.widget_ram_progress, 100, ramPct, false)
                    views.setTextViewText(R.id.widget_btn_hud, if (running) str.stopHud else str.startHud)
                }
                else -> {
                    views.setTextColor(R.id.widget_title, primaryTextColor)
                    views.setInt(R.id.widget_status, "setBackgroundResource", pillBgRes)
                    views.setTextViewText(R.id.widget_status, if (running) str.statusActive else str.statusReady)
                    views.setTextColor(R.id.widget_status, statusColor)

                    views.setInt(R.id.widget_tile_fps, "setBackgroundResource", pillBgRes)
                    views.setInt(R.id.widget_tile_temp, "setBackgroundResource", pillBgRes)
                    views.setInt(R.id.widget_tile_ram, "setBackgroundResource", pillBgRes)

                    views.setTextViewText(R.id.widget_fps_value, fpsCombined)
                    views.setTextColor(R.id.widget_fps_value, primaryTextColor)
                    views.setTextViewText(R.id.widget_fps_label, if (running) "FPS" else str.displayLabel)
                    views.setTextColor(R.id.widget_fps_label, mutedTextColor)

                    views.setTextViewText(R.id.widget_temp_value, tempText)
                    views.setTextColor(R.id.widget_temp_value, primaryTextColor)
                    views.setTextViewText(R.id.widget_temp_label, str.thermalShortLabel)
                    views.setTextColor(R.id.widget_temp_label, mutedTextColor)

                    views.setTextViewText(R.id.widget_ram_value, ramText)
                    views.setTextColor(R.id.widget_ram_value, primaryTextColor)
                    views.setProgressBar(R.id.widget_ram_progress, 100, ramPct, false)

                    views.setTextViewText(R.id.widget_btn_hud, if (running) str.stopHud else str.startHud)
                    views.setInt(R.id.widget_btn_refresh, "setBackgroundResource", btnSecondaryBgRes)
                    views.setTextViewText(R.id.widget_btn_refresh, str.widgetRefreshBtn)
                    views.setTextColor(R.id.widget_btn_refresh, if (style == 2) primaryTextColor else Color.parseColor("#E2E8F0"))
                }
            }

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val openIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val openPi = PendingIntent.getActivity(context, 101, openIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_metrics_row, openPi)
            if (layoutId == R.layout.widget_framepulse || layoutId == R.layout.widget_framepulse_medium) {
                views.setOnClickPendingIntent(R.id.widget_title, openPi)
            }

            val toggleIntent = Intent(context, FramePulseWidgetActionReceiver::class.java).apply {
                action = ACTION_TOGGLE_HUD
            }
            val togglePi = PendingIntent.getBroadcast(context, 102, toggleIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_btn_hud, togglePi)

            if (layoutId == R.layout.widget_framepulse) {
                val refreshIntent = Intent(context, FramePulseWidgetActionReceiver::class.java).apply {
                    action = ACTION_REFRESH
                }
                val refreshPi = PendingIntent.getBroadcast(context, 103, refreshIntent, flags)
                views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPi)
            }

            return views
        }
    }
}

/**
 * Non-exported receiver (`android:exported="false"`) invoked exclusively by FramePulse's own
 * widget PendingIntents so third-party apps cannot toggle OverlayService or trigger Shizuku boosts.
 */
class FramePulseWidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        when (intent.action) {
            FramePulseWidgetProvider.ACTION_TOGGLE_HUD -> {
                Prefs.init(appCtx)
                if (!Settings.canDrawOverlays(appCtx)) {
                    runCatching {
                        appCtx.startActivity(
                            Intent(appCtx, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                    FramePulseWidgetProvider.refreshAll(appCtx, overrideRunning = false)
                } else if (OverlayService.isRunning) {
                    runCatching { appCtx.stopService(Intent(appCtx, OverlayService::class.java)) }
                    FramePulseWidgetProvider.refreshAll(appCtx, overrideRunning = false)
                } else {
                    val started = runCatching {
                        ContextCompat.startForegroundService(
                            appCtx,
                            Intent(appCtx, OverlayService::class.java).apply {
                                action = OverlayService.ACTION_START
                            }
                        )
                        true
                    }.getOrDefault(false)
                    FramePulseWidgetProvider.refreshAll(appCtx, overrideRunning = started)
                }
            }
            FramePulseWidgetProvider.ACTION_REFRESH -> {
                FramePulseWidgetProvider.refreshAll(appCtx, overrideRunning = null)
            }
        }
    }
}
