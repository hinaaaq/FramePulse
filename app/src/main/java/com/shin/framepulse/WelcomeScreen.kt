package com.shin.framepulse

import android.accounts.AccountManager
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
    val bullets: List<String>
)

@Composable
fun WelcomeOnboardingScreen(
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme = LocalAppTheme.current
    val reducedMotion = rememberReducedMotion()
    val lang = AppStrings.resolveLangCode()
    var pageIndex by remember { mutableIntStateOf(0) }
    var isSigningIn by remember { mutableStateOf(false) }

    val pages = remember(lang) {
        when (lang) {
            "id" -> listOf(
                OnboardingPage(
                    badge = "FPS",
                    title = "Selamat Datang di FramePulse",
                    subtitle = "Monitor performa & True Game FPS real-time tanpa root langsung dari perangkat Android kamu.",
                    bullets = listOf(
                        "Pembacaan True Game FPS akurat via Shizuku + SurfaceFlinger",
                        "Ringan, minim overhead, aman tanpa akses root",
                        "Siap untuk Android 15/16 & layar high refresh rate"
                    )
                ),
                OnboardingPage(
                    badge = "FREE",
                    title = "Gratis Tanpa Langganan",
                    subtitle = "Seluruh metrik HUD, tema warna, widget, dan optimasi game terbuka penuh tanpa iklan atau langganan.",
                    bullets = listOf(
                        "HUD lengkap: FPS, 1% Low, CPU, GPU, RAM, Watt & Net",
                        "Tema warna global, widget layar utama & grafik Bezier terbuka gratis",
                        "Preset per-game, Shizuku Tweaks & Benchmark Recorder aktif penuh"
                    )
                ),
                OnboardingPage(
                    badge = "RANK",
                    title = "Hubungkan Akun Google (Opsional)",
                    subtitle = "Tautkan akun Google jika kamu ingin mengirim skor ke papan peringkat global.",
                    bullets = listOf(
                        "Kirim & simpan skor rekaman ke Global Leaderboard",
                        "Klaim identitas nickname kamu dengan kunci perangkat unik",
                        "Opsional: semua fitur HUD berjalan penuh secara offline tanpa login"
                    )
                )
            )
            "ja" -> listOf(
                OnboardingPage(
                    badge = "FPS",
                    title = "FramePulse へようこそ",
                    subtitle = "root不要でリアルタイムの端末温度と True Game FPS を計測できるオーバーレイツールです。",
                    bullets = listOf(
                        "Shizuku + SurfaceFlinger による正確なゲーム FPS と 1% Low 計測",
                        "システム改変なし・低負荷で動作する軽量 HUD",
                        "Android 15/16 および高リフレッシュレート画面に対応"
                    )
                ),
                OnboardingPage(
                    badge = "FREE",
                    title = "完全無料・広告なし",
                    subtitle = "すべてのテレメトリセンサー、HUD レイアウト、テーマ、ウィジェット、最適化機能を広告なしで利用できます。",
                    bullets = listOf(
                        "FPS、1% Low、CPU、GPU、RAM、消費電力、通信速度・Ping 表示",
                        "カラーテーマ、リサイズ対応ウィジェット、ライブ波形グラフを搭載",
                        "ゲーム別プリセット、Shizuku 調整、ベンチマーク記録を収録"
                    )
                ),
                OnboardingPage(
                    badge = "RANK",
                    title = "Google アカウント連携（任意）",
                    subtitle = "グローバルランキングにスコアを送信する場合のみアカウントを連携してください。",
                    bullets = listOf(
                        "ベンチマーク記録をグローバルランキングへ送信",
                        "端末固有キーでゲームごとのニックネームを保護",
                        "任意：すべての HUD 機能と Shizuku ツールはログイン不要・オフラインで動作"
                    )
                )
            )
            "es" -> listOf(
                OnboardingPage(
                    badge = "FPS",
                    title = "Bienvenido a FramePulse",
                    subtitle = "Monitorea temperaturas y FPS reales en Android en tiempo real sin acceso root.",
                    bullets = listOf(
                        "FPS reales y 1% Low precisos mediante Shizuku + SurfaceFlinger",
                        "Superposición ligera sin modificaciones de sistema ni root",
                        "Preparado para Android 15/16 y pantallas de alta tasa de refresco"
                    )
                ),
                OnboardingPage(
                    badge = "FREE",
                    title = "Gratis y Sin Suscripciones",
                    subtitle = "Todos los sensores, diseños HUD, temas, widgets y ajustes de Shizuku están desbloqueados sin anuncios.",
                    bullets = listOf(
                        "HUD completo: FPS, 1% Low, CPU, GPU, RAM, consumo y red",
                        "Temas globales, widgets redimensionables y gráfica Bezier en vivo",
                        "Ajustes por juego, herramientas Shizuku y grabador de benchmark"
                    )
                ),
                OnboardingPage(
                    badge = "RANK",
                    title = "Vincular Cuenta Google (Opcional)",
                    subtitle = "Vincula tu cuenta solo si deseas enviar puntuaciones a la clasificación global.",
                    bullets = listOf(
                        "Envía sesiones grabadas a la Clasificación Global",
                        "Protege tu apodo por juego mediante clave única de instalación",
                        "Opcional: todas las funciones HUD operan sin conexión ni inicio de sesión"
                    )
                )
            )
            "pt" -> listOf(
                OnboardingPage(
                    badge = "FPS",
                    title = "Bem-vindo ao FramePulse",
                    subtitle = "Monitore temperaturas e FPS reais em tempo real no Android sem precisar de root.",
                    bullets = listOf(
                        "FPS real e 1% Low precisos via Shizuku + SurfaceFlinger",
                        "Overlay leve sem modificações no sistema e sem root",
                        "Pronto para Android 15/16 e telas de alta taxa de atualização"
                    )
                ),
                OnboardingPage(
                    badge = "FREE",
                    title = "Gratuito e Sem Assinaturas",
                    subtitle = "Todos os sensores, estilos de HUD, temas, widgets e ajustes Shizuku liberados sem anúncios.",
                    bullets = listOf(
                        "HUD completo: FPS, 1% Low, CPU, GPU, RAM, consumo e rede",
                        "Temas globais, widgets redimensionáveis e gráfico Bezier ao vivo",
                        "Perfis por jogo, ajustes Shizuku e gravador de benchmark inclusos"
                    )
                ),
                OnboardingPage(
                    badge = "RANK",
                    title = "Vincular Conta Google (Opcional)",
                    subtitle = "Vincule sua conta apenas se quiser enviar pontuações ao ranking global.",
                    bullets = listOf(
                        "Envie sessões gravadas ao Ranking Global",
                        "Proteja seu apelido por jogo com chave única do dispositivo",
                        "Opcional: todo o HUD e ferramentas Shizuku funcionam offline sem login"
                    )
                )
            )
            else -> listOf(
                OnboardingPage(
                    badge = "FPS",
                    title = "Welcome to FramePulse",
                    subtitle = "Monitor real-time system thermals & True Game FPS on Android without root access.",
                    bullets = listOf(
                        "Accurate True Game FPS & 1% Low via Shizuku + SurfaceFlinger",
                        "Lightweight overlay with zero root modifications",
                        "Built for Android 15/16 & high-refresh-rate displays"
                    )
                ),
                OnboardingPage(
                    badge = "FREE",
                    title = "Free With No Subscriptions",
                    subtitle = "Every telemetry sensor, HUD layout, color theme, widget, and Shizuku performance tool is unlocked with zero ads.",
                    bullets = listOf(
                        "Full HUD: FPS, 1% Low, CPU, GPU, RAM, Power Draw & Network",
                        "Global color themes, resizable home widgets & live Bezier sparkline",
                        "Per-game presets, Shizuku Tweaks & Benchmark Recorder included"
                    )
                ),
                OnboardingPage(
                    badge = "RANK",
                    title = "Link Google Account (Optional)",
                    subtitle = "Optional account link for submitting recorded scores to the Global Leaderboard.",
                    bullets = listOf(
                        "Submit recorded benchmark sessions to the Global Leaderboard",
                        "Protect your leaderboard nickname per game with a device key",
                        "Optional: all HUD & Shizuku features work offline without login"
                    )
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
                        AppStrings.pick(
                            en = "Connected as $normalized",
                            id = "Terhubung sebagai $normalized",
                            ja = "$normalized として連携しました",
                            es = "Conectado como $normalized",
                            pt = "Conectado como $normalized"
                        ),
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
                AppStrings.pick(
                    en = "Google Account Picker is unavailable on this device",
                    id = "Google Account Picker tidak tersedia di perangkat ini",
                    ja = "この端末では Google アカウント選択を利用できません",
                    es = "El selector de cuentas de Google no está disponible",
                    pt = "O seletor de contas do Google não está disponível"
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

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
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FramePulseLogoMark(accent = theme.accent, modifier = Modifier.size(30.dp))
                    Text(
                        text = "FramePulse",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp
                    )
                }
                if (pageIndex < pages.lastIndex) {
                    TextButton(
                        onClick = { pageIndex = pages.lastIndex },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = AppStrings.pick(en = "Skip", id = "Lewati", ja = "スキップ", es = "Omitir", pt = "Pular"),
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(44.dp))
                }
            }

            // Scrollable middle region prevents clipping in Landscape or large font scales (#10).
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = pageIndex,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val forward = targetState > initialState
                            val slideIn = slideInHorizontally(
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) { width -> if (forward) width / 4 else -width / 4 } + fadeIn(tween(220))
                            val slideOut = slideOutHorizontally(
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) { width -> if (forward) -width / 4 else width / 4 } + fadeOut(tween(180))
                            slideIn togetherWith slideOut
                        }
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
                                .size(76.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(theme.accent.copy(alpha = 0.12f))
                                .border(1.2.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        ) {
                            Text(
                                text = p.badge,
                                color = theme.accent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = p.title,
                            color = TextPrimary,
                            fontSize = 21.sp,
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

                        Spacer(modifier = Modifier.height(18.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(theme.cardBg)
                                .border(1.dp, theme.borderSubtle, RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            p.bullets.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(theme.accent)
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
                                    .background(theme.surfaceElevated)
                                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = AppStrings.pick(
                                        en = "Note: All HUD telemetry, themes, and Shizuku tools work offline without login. Linking Google is optional for the Global Leaderboard.",
                                        id = "Catatan: Seluruh fitur HUD, tema, dan Shizuku Tweaks dapat digunakan tanpa login. Akun Google hanya opsional untuk Leaderboard.",
                                        ja = "注記：HUD 計測・テーマ・Shizuku 機能はすべてログイン不要で使えます。Google 連携はランキング送信時のみ任意です。",
                                        es = "Nota: El HUD, los temas y las herramientas Shizuku funcionan sin iniciar sesión. Vincular Google es opcional para la clasificación.",
                                        pt = "Nota: O HUD, os temas e as ferramentas Shizuku funcionam sem login. Vincular o Google é opcional apenas para o ranking."
                                    ),
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.5.sp
                                )
                            }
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
                    pages.forEachIndexed { idx, _ ->
                        val active = idx == pageIndex
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 8.dp,
                            animationSpec = if (reducedMotion) tween(0) else tween(260, easing = FastOutSlowInEasing),
                            label = "dot_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(if (active) theme.accent else theme.borderSubtle)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, theme.borderSubtle)
                            ) {
                                Text(
                                    AppStrings.pick(en = "Back", id = "Kembali", ja = "戻る", es = "Atrás", pt = "Voltar"),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Button(
                            onClick = { pageIndex += 1 },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.accent,
                                contentColor = contrastOn(theme.accent)
                            )
                        ) {
                            Text(
                                text = AppStrings.pick(en = "Next", id = "Lanjut", ja = "次へ", es = "Siguiente", pt = "Avançar"),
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
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accent,
                            contentColor = contrastOn(theme.accent)
                        )
                    ) {
                        Text(
                            text = AppStrings.pick(
                                en = "Start Using FramePulse",
                                id = "Mulai Pakai FramePulse",
                                ja = "FramePulse を始める",
                                es = "Empezar a usar FramePulse",
                                pt = "Começar a usar o FramePulse"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { launchGoogleLogin() },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, theme.borderSubtle)
                    ) {
                        Text(
                            text = if (isSigningIn) {
                                AppStrings.pick(
                                    en = "Connecting Google Account...",
                                    id = "Menghubungkan Akun Google...",
                                    ja = "Google アカウント連携中...",
                                    es = "Conectando cuenta de Google...",
                                    pt = "Conectando conta do Google..."
                                )
                            } else {
                                AppStrings.pick(
                                    en = "Link Google Account (Optional)",
                                    id = "Hubungkan Akun Google (Opsional)",
                                    ja = "Google アカウントを連携（任意）",
                                    es = "Vincular cuenta de Google (Opcional)",
                                    pt = "Vincular conta Google (Opcional)"
                                )
                            },
                            color = theme.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
