package com.shin.framepulse

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class CrashActivity : ComponentActivity() {

    companion object {
        const val EXTRA_LOG = "extra_crash_log"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        val fallback = Prefs.lastCrashLog.ifBlank {
            AppStrings.pick(
                en = "No error details available.",
                id = "Tidak ada detail error.",
                ja = "エラー詳細がありません。",
                es = "No hay detalles del error.",
                pt = "Nenhum detalhe de erro disponível."
            )
        }
        val logText = intent.getStringExtra(EXTRA_LOG)?.takeIf { it.isNotBlank() } ?: fallback
        val appTheme = runCatching {
            AppThemeManager.loadTheme(this, SupportConfig.isOwnerEmail(Prefs.linkedGoogleEmail))
        }.getOrDefault(AppThemeManager.allThemes.first())

        setContent {
            CompositionLocalProvider(LocalAppTheme provides appTheme) {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = appTheme.accent,
                        background = appTheme.bgDark,
                        surface = appTheme.cardBg
                    )
                ) {
                    CrashScreen(
                        logText = logText,
                        onCopy = {
                            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("FramePulse Crash Log", logText))
                            Toast.makeText(
                                this,
                                AppStrings.pick(
                                    en = "Crash log copied to clipboard",
                                    id = "Log crash berhasil disalin",
                                    ja = "クラッシュログをコピーしました",
                                    es = "Registro de error copiado",
                                    pt = "Log de falha copiado"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onRestart = {
                            val restartIntent = Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            }
                            startActivity(restartIntent)
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CrashScreen(
    logText: String,
    onCopy: () -> Unit,
    onRestart: () -> Unit
) {
    val theme = LocalAppTheme.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgDark)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = "FramePulse Crash Guard",
            color = CrimsonAccent,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = AppStrings.pick(
                en = "An unexpected error was caught. Copy the log below so it can be diagnosed.",
                id = "Aplikasi menangkap error tak terduga. Salin log di bawah ini untuk langsung diperbaiki.",
                ja = "予期しないエラーが発生しました。診断のため下のログをコピーしてください。",
                es = "Se detectó un error inesperado. Copia el registro inferior para diagnosticarlo.",
                pt = "Um erro inesperado foi detectado. Copie o log abaixo para diagnóstico."
            ),
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(theme.cardBg)
                .border(1.dp, CrimsonAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
        ) {
            Text(
                text = logText,
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 16.sp
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onCopy,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
            ) {
                Text(
                    AppStrings.pick(en = "Copy Log", id = "Salin Log", ja = "ログをコピー", es = "Copiar Log", pt = "Copiar Log"),
                    color = contrastOn(theme.accent),
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Button(
                onClick = onRestart,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.surfaceElevated)
            ) {
                Text(
                    AppStrings.pick(en = "Restart App", id = "Buka Ulang", ja = "再起動", es = "Reiniciar", pt = "Reiniciar"),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
