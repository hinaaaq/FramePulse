package com.shin.framepulse

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GamePresetDialog(
    onApplied: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme = LocalAppTheme.current
    var busyId by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = theme.cardBg),
            border = BorderStroke(1.dp, theme.borderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    AppStrings.pick(
                        en = "Per-Game Presets (Shizuku)",
                        id = "Preset Per-Game (Shizuku)",
                        ja = "ゲーム別プリセット (Shizuku)",
                        es = "Ajustes por Juego (Shizuku)",
                        pt = "Perfis por Jogo (Shizuku)"
                    ),
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    AppStrings.pick(
                        en = "Applies Android Game Mode, target FPS, and fast animation scale at 1:1 native resolution.",
                        id = "Menerapkan Android Game Mode, target FPS, dan skala animasi pada resolusi native 1:1.",
                        ja = "ネイティブ 1:1 解像度を維持したまま Android ゲームモードと目標 FPS を適用します。",
                        es = "Aplica Android Game Mode, FPS objetivo y animaciones rápidas a resolución nativa 1:1.",
                        pt = "Aplica Android Game Mode, FPS alvo e animações rápidas na resolução nativa 1:1."
                    ),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameProfileEngine.presets.forEach { preset ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = theme.surfaceElevated),
                            border = BorderStroke(1.dp, theme.borderSubtle)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(preset.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(preset.summary, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                            if (prompt != null) {
                                                Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            busyId = preset.id
                                            scope.launch {
                                                val (ok, msg) = withContext(Dispatchers.IO) {
                                                    GameBooster.applyGamePreset(preset)
                                                }
                                                busyId = null
                                                if (ok) onApplied()
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        enabled = busyId == null,
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(9.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                                    ) {
                                        Text(
                                            if (busyId == preset.id) {
                                                AppStrings.pick(
                                                    en = "Applying...",
                                                    id = "Menerapkan...",
                                                    ja = "適用中...",
                                                    es = "Aplicando...",
                                                    pt = "Aplicando..."
                                                )
                                            } else {
                                                AppStrings.pick(
                                                    en = "Apply",
                                                    id = "Terapkan",
                                                    ja = "適用",
                                                    es = "Aplicar",
                                                    pt = "Aplicar"
                                                )
                                            },
                                            color = contrastOn(theme.accent),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val prompt = ShizukuShell.ensureReadyOrPrompt(context)
                                            if (prompt != null) {
                                                Toast.makeText(context, prompt, Toast.LENGTH_SHORT).show()
                                                return@OutlinedButton
                                            }
                                            busyId = preset.id
                                            scope.launch {
                                                val (_, msg) = withContext(Dispatchers.IO) { GameBooster.resetGamePreset(preset) }
                                                busyId = null
                                                onApplied()
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        enabled = busyId == null,
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(9.dp),
                                        border = BorderStroke(1.dp, theme.borderSubtle)
                                    ) {
                                        Text(
                                            AppStrings.pick(en = "Reset", id = "Reset", ja = "リセット", es = "Restablecer", pt = "Redefinir"),
                                            color = TextPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text(
                        AppStrings.pick(en = "Close", id = "Tutup", ja = "閉じる", es = "Cerrar", pt = "Fechar"),
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
