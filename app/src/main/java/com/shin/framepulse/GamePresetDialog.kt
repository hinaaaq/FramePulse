package com.shin.framepulse

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.shin.framepulse.v110.FramePulseV110Bridge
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
    val isId = AppStrings.resolveLangCode() == "id"
    var busyId by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = theme.cardBg),
            border = BorderStroke(1.dp, theme.borderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    if (isId) "Preset Per-Game (Shizuku)" else "Per-Game Presets (Shizuku)",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    if (isId) "Menerapkan Android Game Mode, target FPS, dan skala animasi pada resolusi native 1:1."
                    else "Applies Android Game Mode, target FPS, and animation scale at 1:1 native resolution.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = GameProfileEngine.presets, key = { it.id }) { preset ->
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
                                                    val res = GameBooster.applyGamePreset(preset)
                                                    if (res.first) {
                                                        runCatching { FramePulseV110Bridge(context).selectGameProfile(preset.name) }
                                                    }
                                                    res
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
                                                if (isId) "Menerapkan..." else "Applying..."
                                            } else {
                                                if (isId) "Terapkan" else "Apply"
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
                                        Text("Reset", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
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
                    Text(if (isId) "Tutup" else "Close", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
