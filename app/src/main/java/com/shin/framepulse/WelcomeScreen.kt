package com.shin.framepulse

import android.accounts.AccountManager
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

private data class OnboardingPage(
    val badge: String,
    val title: String,
    val subtitle: String,
    val bullets: List<String>,
    val accent: Color
)

@Composable
fun WelcomeOnboardingScreen(
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isId = AppStrings.resolveLangCode() == "id"
    var pageIndex by remember { mutableIntStateOf(0) }
    var isSigningIn by remember { mutableStateOf(false) }

    val pages = remember(isId) {
        if (isId) {
            listOf(
                OnboardingPage(
                    badge = "FPS",
                    title = "Selamat Datang di FramePulse",
                    subtitle = "Monitor performa & True Game FPS real-time tanpa root langsung dari perangkat Android kamu.",
                    bullets = listOf(
                        "Pembacaan True Game FPS akurat via Shizuku + SurfaceFlinger",
                        "Ringan, minim overhead, 100% aman tanpa akses root",
                        "Siap untuk Android 16 & layar high refresh rate"
                    ),
                    accent = Color(0xFF00E5FF)
                ),
                OnboardingPage(
                    badge = "100%",
                    title = "100% Gratis Tanpa Langganan",
                    subtitle = "Seluruh metrik HUD, 7 tema warna, dan optimasi game terbuka penuh selamanya tanpa iklan atau langganan.",
                    bullets = listOf(
                        "HUD lengkap: FPS, 1% Low, CPU, GPU, RAM, Watt & Net",
                        "Semua 7 tema global, 5 aksen neon & grafik Bezier terbuka gratis",
                        "Preset per-game, Shizuku Tweaks & Benchmark Recorder aktif penuh"
                    ),
                    accent = Color(0xFF10B981)
                ),
                OnboardingPage(
                    badge = "G",
                    title = "Hubungkan Akun Google (Opsional)",
                    subtitle = "Tautkan akun Google jika kamu ingin masuk ke papan peringkat global.",
                    bullets = listOf(
                        "Kirim & simpan skor benchmark ke Verified Global Leaderboard",
                        "Klaim identitas nickname kamu agar tidak dipakai pemain lain",
                        "100% opsional — semua fitur HUD berjalan penuh tanpa login"
                    ),
                    accent = Color(0xFF60A5FA)
                )
            )
        } else {
            listOf(
                OnboardingPage(
                    badge = "FPS",
                    title = "Welcome to FramePulse",
                    subtitle = "Monitor real-time system thermals & True Game FPS on Android without root access.",
                    bullets = listOf(
                        "Accurate True Game FPS & 1% Low via Shizuku + SurfaceFlinger",
                        "Ultra-lightweight overlay with zero root modifications",
                        "Built for Android 16 & high-refresh-rate displays"
                    ),
                    accent = Color(0xFF00E5FF)
                ),
                OnboardingPage(
                    badge = "100%",
                    title = "100% Free — No Subscriptions",
                    subtitle = "Every telemetry sensor, HUD layout, color theme, and Shizuku performance tool is unlocked forever with zero ads.",
                    bullets = listOf(
                        "Full HUD: FPS, 1% Low, CPU, GPU, RAM, Power Draw & Network",
                        "All 7 global themes, 5 neon accents & live Bezier sparkline unlocked",
                        "Per-game presets, Shizuku Tweaks & Benchmark Recorder included"
                    ),
                    accent = Color(0xFF10B981)
                ),
                OnboardingPage(
                    badge = "G",
                    title = "Link Google Account (Optional)",
                    subtitle = "Optional account link for submitting verified scores to the Global Leaderboard.",
                    bullets = listOf(
                        "Submit verified benchmark sessions to the Global Leaderboard",
                        "Protect your leaderboard nickname per game",
                        "100% optional — all HUD & Shizuku features work offline without login"
                    ),
                    accent = Color(0xFF60A5FA)
                )
            )
        }
    }

    val googlePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = result.data
                ?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
                ?.trim()
                .orEmpty()
            if (picked.isNotBlank()) {
                val normalized = picked.lowercase(Locale.US)
                Prefs.linkedGoogleEmail = normalized
                scope.launch {
                    isSigningIn = false
                    Toast.makeText(
                        context,
                        if (isId) "Terhubung sebagai $normalized" else "Connected as $normalized",
                        Toast.LENGTH_SHORT
                    ).show()
                    onFinish()
                }
                return@rememberLauncherForActivityResult
            }
        }
        isSigningIn = false
    }

    fun launchGoogleLogin() {
        try {
            isSigningIn = true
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
            isSigningIn = false
            Toast.makeText(
                context,
                if (isId) "Google Account Picker tidak tersedia di perangkat ini"
                else "Google Account Picker is unavailable on this device",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val theme = LocalAppTheme.current
    val infiniteTransition = rememberInfiniteTransition(label = "welcome_pulse")
    val pulseScaleState = infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val currentPage = pages[pageIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(theme.bgDark, theme.cardBg, theme.bgDark)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FramePulseLogoMark(accent = currentPage.accent, modifier = Modifier.size(28.dp))
                    Text(
                        text = "FRAMEPULSE",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }
                if (pageIndex < pages.lastIndex) {
                    TextButton(onClick = { pageIndex = pages.lastIndex }) {
                        Text(
                            text = if (isId) "Lewati" else "Skip",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(36.dp))
                }
            }

            AnimatedContent(
                targetState = pageIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    ) { width -> if (forward) width / 3 else -width / 3 } + fadeIn(tween(260))
                    val slideOut = slideOutHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ) { width -> if (forward) -width / 3 else width / 3 } + fadeOut(tween(200))
                    slideIn togetherWith slideOut
                },
                label = "onboarding_slide"
            ) { idx ->
                val p = pages[idx]
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                // Deferred to RenderThread — zero recomposition per frame!
                                val s = pulseScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(p.accent.copy(alpha = 0.14f))
                            .border(1.5.dp, p.accent.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Text(
                            text = p.badge,
                            color = p.accent,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = p.title,
                        color = TextPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = p.subtitle,
                        color = TextSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(theme.cardBg.copy(alpha = 0.92f))
                            .border(1.dp, p.accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        p.bullets.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(p.accent)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    if (idx == pages.lastIndex) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AmberVolt.copy(alpha = 0.10f))
                                .border(1.dp, AmberVolt.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = if (isId) {
                                    "Catatan: Seluruh fitur HUD, tema, dan Shizuku Tweaks dapat digunakan tanpa login. Akun Google hanya opsional untuk Leaderboard."
                                } else {
                                    "Note: All HUD telemetry, themes, & Shizuku tools work 100% free offline without login. Linking Google is only optional for the Global Leaderboard."
                                },
                                color = Color(0xFFFCD34D),
                                fontSize = 11.5.sp,
                                lineHeight = 16.5.sp
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pages.forEachIndexed { idx, p ->
                        val active = idx == pageIndex
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 26.dp else 8.dp,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            label = "dot_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(if (active) p.accent else theme.borderSubtle)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (pageIndex < pages.lastIndex) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pageIndex > 0) {
                            OutlinedButton(
                                onClick = { pageIndex -= 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, theme.borderSubtle)
                            ) {
                                Text(if (isId) "Kembali" else "Back", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = { pageIndex += 1 },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = currentPage.accent,
                                contentColor = Color(0xFF041019)
                            )
                        ) {
                            Text(
                                text = if (isId) "Lanjut" else "Next",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = { onFinish() },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldNeon,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            text = if (isId) "Mulai Pakai FramePulse" else "Start Using FramePulse",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(9.dp))

                    OutlinedButton(
                        onClick = { launchGoogleLogin() },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (isSigningIn) {
                                if (isId) "Menghubungkan Akun Google..." else "Connecting Google Account..."
                            } else {
                                if (isId) "Hubungkan Akun Google (Opsional)" else "Link Google Account (Optional)"
                            },
                            color = Color(0xFF60A5FA),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
