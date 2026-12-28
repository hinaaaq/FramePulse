package com.shin.framepulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

@Immutable
data class DeviceCapabilities(
    val androidApiLevel: Int,
    val androidApiReady: Boolean,
    val overlayReady: Boolean,
    val notificationReady: Boolean,
    val shizukuBinderAlive: Boolean,
    val shizukuGranted: Boolean,
    val surfaceFlingerReady: Boolean,
    val gameModeReady: Boolean
) {
    val tierLabel: String
        get() = if (shizukuGranted) "TIER 2 • SHIZUKU" else "TIER 1 • STANDARD"
}

object CapabilityEngine {
    fun inspect(
        context: Context,
        telemetry: TelemetryData = TelemetryHub.latest,
        shizukuBinderOverride: Boolean? = null,
        shizukuGrantedOverride: Boolean? = null
    ): DeviceCapabilities {
        val api = Build.VERSION.SDK_INT
        val overlay = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val binder = shizukuBinderOverride ?: ShizukuShell.isBinderAlive()
        val shizukuOk = shizukuGrantedOverride ?: ShizukuShell.isReady()
        val sfReady = shizukuOk || telemetry.isTrueGameFps
        val gameModeOk = shizukuOk && api >= Build.VERSION_CODES.S

        return DeviceCapabilities(
            androidApiLevel = api,
            androidApiReady = true,
            overlayReady = overlay,
            notificationReady = notifOk,
            shizukuBinderAlive = binder,
            shizukuGranted = shizukuOk,
            surfaceFlingerReady = sfReady,
            gameModeReady = gameModeOk
        )
    }
}

@Composable
fun CapabilityStatusCard(
    caps: DeviceCapabilities,
    accent: Color,
    str: AppLocaleStrings = AppStrings.forLang(),
    onOpenSetup: () -> Unit
) {
    val modeBadge = if (caps.shizukuGranted) str.modeFull else str.modeBasic
    CyberCard {
        SectionTitle(
            title = str.systemStatusTitle,
            badge = modeBadge,
            accent = accent,
            iconType = "device"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CapabilityBadgeItem(
                label = "Android ${Build.VERSION.RELEASE}",
                active = caps.androidApiReady,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            CapabilityBadgeItem(
                label = str.shizukuAccessLabel,
                active = caps.shizukuGranted,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CapabilityBadgeItem(
                label = str.trueFpsSensorLabel,
                active = caps.surfaceFlingerReady,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            CapabilityBadgeItem(
                label = str.perfModeLabel,
                active = caps.gameModeReady,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }

        if (!caps.shizukuGranted) {
            Spacer(Modifier.height(9.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .tactileClickable(role = androidx.compose.ui.semantics.Role.Button) { onOpenSetup() }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = str.enableShizukuHint,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.5.sp
                )
            }
        }
    }
}

@Composable
private fun CapabilityBadgeItem(
    label: String,
    active: Boolean,
    accent: Color = EmeraldNeon,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val color = if (active) accent else TextMuted
    val symbol = if (active) "✓" else "-"
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.09f) else theme.bgDark.copy(alpha = 0.65f))
            .border(
                width = 1.dp,
                color = if (active) accent.copy(alpha = 0.30f) else theme.borderSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (active) TextPrimary else TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = symbol,
            color = color,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
        )
    }
}
