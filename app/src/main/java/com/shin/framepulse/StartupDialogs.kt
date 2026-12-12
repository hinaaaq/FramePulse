package com.shin.framepulse

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * First-launch language selector. Always displayed in English before the user picks a language.
 */
@Composable
fun FirstLaunchLanguageScreen(
    onSelectLanguage: (String) -> Unit
) {
    val theme = LocalAppTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgDark)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(theme.cardBg)
                .border(1.dp, theme.borderSubtle, RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FramePulseLogoMark(accent = theme.accent, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                text = "FRAMEPULSE",
                color = theme.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Choose Your Language",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Select your preferred language for FramePulse. You can change this anytime in Setup.",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { onSelectLanguage("en") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
            ) {
                Text(
                    text = "English",
                    color = Color.Black,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onSelectLanguage("id") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, theme.borderSubtle)
            ) {
                Text(
                    text = "Bahasa Indonesia",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Shown only when updating from an older version (not on fresh install).
 */
@Composable
fun WhatsNewUpdateDialog(
    versionName: String,
    isId: Boolean,
    onDismiss: () -> Unit
) {
    val title = if (isId) "Baru di v$versionName" else "What's New in v$versionName"
    val subtitle = if (isId) {
        "FramePulse berhasil diperbarui! Berikut perubahan & fitur terbaru:"
    } else {
        "FramePulse has been updated! Here are the latest changes & features:"
    }
    val theme = LocalAppTheme.current
    val items = if (isId) {
        listOf(
            "• Audit Stabilitas & Keamanan Inti: Perbaikan race-condition ShizukuShell & PingProbe, perlindungan crash executor OverlayService, serta fallback ekspor PNG untuk Android 8–9.",
            "• Perbaikan Session & Network Guard: Auto-whitelist game baru saat BG Guard aktif, verifikasi pemulihan Refresh Rate, dan auto-restore sesi non-Shizuku.",
            "• Desain UI Lebih Bersih & Presisi: Hierarki kartu tonal modern tanpa glow berlebihan, kontras tombol adaptif otomatis (WCAG), dan header aplikasi lebih rapi.",
            "• SemVer Beta Update Checker & Backend Hardening: Deteksi update dari kanal Beta ke Stabil, proteksi anti-flood & anti-duplikasi nickname case-insensitive di Leaderboard."
        )
    } else {
        listOf(
            "• Core Stability & Security Audit: Fixed ShizukuShell & PingProbe race conditions, OverlayService shutdown crash guard, and Android 8–9 PNG export fallback.",
            "• Session & Network Guard Fixes: Dynamic game UID whitelisting when BG Guard is active, verified Refresh Rate restore, and non-Shizuku session recovery.",
            "• Refined Production UI: Cleaner tonal card surfaces without excessive neon wash, adaptive WCAG button contrast across all themes, and a cleaner top bar.",
            "• Beta SemVer Updater & Worker Hardening: Proper Beta-to-Stable update detection, leaderboard rate-limiting, and case-insensitive nickname protection."
        )
    }
    val btnLabel = if (isId) "Mantap, Lanjut" else "Got It"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardBg,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.surfaceElevated)
                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { line ->
                    Text(
                        text = line,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
            ) {
                Text(
                    text = btnLabel,
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }
        }
    )
}
