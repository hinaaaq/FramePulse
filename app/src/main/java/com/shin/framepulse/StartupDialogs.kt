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
    val detectedCode = AppStrings.resolveLangCode("auto")
    val detectedName = when (detectedCode) {
        "id" -> "Bahasa Indonesia"
        "ja" -> "日本語"
        "es" -> "Español"
        "pt" -> "Português"
        else -> "English"
    }
    val options = listOf(
        "auto" to "System Auto ($detectedName)",
        "en" to "English",
        "id" to "Bahasa Indonesia",
        "ja" to "日本語",
        "es" to "Español",
        "pt" to "Português"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgDark)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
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
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Choose Language / Pilih Bahasa",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Select your interface language. You can change this anytime in Settings.",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(18.dp))
            options.forEachIndexed { index, (code, label) ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                if (index == 0) {
                    Button(
                        onClick = { onSelectLanguage(code) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                    ) {
                        Text(
                            text = label,
                            color = contrastOn(theme.accent),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { onSelectLanguage(code) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, theme.borderSubtle)
                    ) {
                        Text(
                            text = label,
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
    onDismiss: () -> Unit
) {
    val lang = AppStrings.resolveLangCode()
    val title = when (lang) {
        "id" -> "Baru di v$versionName"
        "ja" -> "v$versionName の更新内容"
        "es" -> "Novedades en v$versionName"
        "pt" -> "Novidades na v$versionName"
        else -> "What's New in v$versionName"
    }
    val subtitle = when (lang) {
        "id" -> "Pembaruan aksesibilitas, kalibrasi kontras WCAG AA, widget Liquid Glass, dan perbaikan inti:"
        "ja" -> "アクセシビリティ強化、WCAG AAコントラスト調整、Liquid Glassウィジェット、各種修正:"
        "es" -> "Mejoras de accesibilidad, contraste WCAG AA, widgets Liquid Glass y correcciones:"
        "pt" -> "Melhorias de acessibilidade, contraste WCAG AA, widgets Liquid Glass e correções:"
        else -> "Accessibility upgrades, WCAG AA contrast calibration, Liquid Glass widgets, and core fixes:"
    }
    val theme = LocalAppTheme.current
    val items = when (lang) {
        "id" -> listOf(
            "• Seluruh 9 tema aplikasi dan widget Kaca Terang kini dikalibrasi memenuhi standar kontras teks WCAG AA (4.5:1+).",
            "• Area sentuh minimum 44dp, dukungan TalkBack/fokus keyboard, serta penghormatan setelan sistem kurangi animasi.",
            "• Peringkat Global kini dilengkapi indikator pemuatan jelas dan tombol coba lagi saat jaringan gagal.",
            "• Widget layar utama bebas ukuran (1×1 sampai 4×2) dengan gaya Liquid Glass, Slate Gelap, dan Kaca Terang.",
            "• Ikon custom dari foto galeri dengan pemotong interaktif, koreksi rotasi EXIF, dan 5 bahasa penuh."
        )
        "ja" -> listOf(
            "• 全9テーマとフロストライトウィジェットの配色がWCAG AA文字コントラスト基準（4.5:1以上）に準拠しました。",
            "• 最小44dpのタップ領域、キーボードフォーカス表示、システムのアニメーション無効設定に対応しました。",
            "• グローバルランキングの読み込み表示と通信エラー時の再試行ボタンを追加しました。",
            "• 1×1から4×2までリサイズ可能なLiquid Glass / ダーク / フロストライトのホームウィジェットを搭載。",
            "• EXIF回転補正付きのギャラリー写真アイコン切り抜き機能と5言語ローカライズを収録。"
        )
        "es" -> listOf(
            "• Los 9 temas de la aplicación y el widget Claro ahora cumplen el contraste WCAG AA (4.5:1+) en todo el texto.",
            "• Áreas táctiles mínimas de 44dp, indicadores de enfoque para teclado y soporte para reducir animaciones.",
            "• La clasificación global añade estado de carga claro y botón de reintento ante fallos de red.",
            "• Widget redimensionable (1×1 a 4×2) con estilos Liquid Glass, Oscuro y Claro en tiempo real.",
            "• Icono personalizado desde galería con recorte interactivo, corrección EXIF y soporte en 5 idiomas."
        )
        "pt" -> listOf(
            "• Todos os 9 temas do app e o widget Claro agora atendem ao contraste WCAG AA (4.5:1+) em todos os textos.",
            "• Áreas de toque mínimas de 44dp, foco visível por teclado e suporte à redução de animações do sistema.",
            "• O ranking global agora exibe estado de carregamento claro e botão para tentar novamente em falhas de rede.",
            "• Widget redimensionável (1×1 a 4×2) com estilos Liquid Glass, Escuro e Claro em tempo real.",
            "• Ícone personalizado da galeria com recorte interativo, correção EXIF e tradução em 5 idiomas."
        )
        else -> listOf(
            "• Calibrated all 9 app themes and the Frosted Light widget to pass WCAG AA (4.5:1+) text contrast.",
            "• Enforced 44dp minimum touch targets, visible keyboard/D-Pad focus, TalkBack roles, and reduced-motion support.",
            "• Added explicit loading feedback and network error retry recovery to the Global Leaderboard.",
            "• Resizable home screen widget (1×1 to 4×2) with Liquid Glass, Slate Dark, and Frosted Light styles.",
            "• Custom gallery photo icon cropper with EXIF orientation correction and full 5-language support."
        )
    }
    val btnLabel = when (lang) {
        "id" -> "Lanjut"
        "ja" -> "続ける"
        "es" -> "Continuar"
        "pt" -> "Continuar"
        else -> "Continue"
    }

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
                modifier = Modifier.heightIn(min = 44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
            ) {
                Text(
                    text = btnLabel,
                    color = contrastOn(theme.accent),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }
        }
    )
}
