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
    val lang = AppStrings.resolveLangCode()
    val title = when (lang) {
        "id" -> "Baru di v$versionName"
        "ja" -> "v$versionName の新機能と修正"
        "es" -> "Novedades en v$versionName"
        "pt" -> "Novidades na v$versionName"
        else -> "What's New in v$versionName"
    }
    val subtitle = when (lang) {
        "id" -> "FramePulse diperbarui dengan tampilan baru, widget Liquid Glass, dan perbaikan menyeluruh:"
        "ja" -> "新しいデザイン、Liquid Glassウィジェット、各種不具合修正が含まれています:"
        "es" -> "FramePulse se actualizó con nuevo diseño, widgets Liquid Glass y correcciones:"
        "pt" -> "O FramePulse foi atualizado com novo visual, widgets Liquid Glass e correções:"
        else -> "FramePulse has been updated with a cleaner design, Liquid Glass widgets, and core fixes:"
    }
    val theme = LocalAppTheme.current
    val items = when (lang) {
        "id" -> listOf(
            "• Widget Layar Utama Bebas Ukuran (1×1–4×2) & Liquid Glass: 5 layout responsif dengan 3 gaya (Liquid Glass, Slate Gelap, Kaca Terang), animasi ripple, status live, dan bar RAM.",
            "• Ikon Custom dari Galeri + Crop Interaktif: Pilih foto langsung, atur posisi/zoom (pinch & slider) dengan perbaikan rotasi EXIF, lalu pasang ke Layar Utama dan logo app.",
            "• Desain Slate Clean & Navigasi Sub-Tab: Tema default lebih tenang, kartu 2 kolom seimbang, sub-tab rapi di Monitor/Aplikasi/Setelan, dan terjemahan penuh 5 bahasa (EN, ID, JA, ES, PT).",
            "• Perbaikan Widget & One UI: Fix pratinjau pin widget One UI, fix teks numpuk di ukuran kecil, fix race condition tombol HUD widget, serta sinkronisasi otomatis tiap 15 detik.",
            "• Stabilitas Inti, Rotasi & Backend: Simpan state tab saat rotasi layar, fix ShizukuShell/PingProbe/NetworkStabilizer, fallback ekspor PNG Android 8–9, dan hardening Leaderboard Worker."
        )
        "ja" -> listOf(
            "• リサイズ対応ウィジェット (1×1〜4×2) & Liquid Glass: 5段階のレスポンシブ配置と3スタイル（Liquid Glass / ダーク / フロストライト）、ライブ状態表示、RAMバーを搭載。",
            "• ギャラリー写真アイコン & 切り抜き編集: EXIF回転補正付きでドラッグ・ピンチ・スライダーによる切り抜き調整に対応し、ホーム画面ショートカットとアプリ内ロゴへ反映。",
            "• Slate Clean UI & サブタブ構成: 落ち着いた標準テーマ、均等な2列カード、サブタブによる整理、5言語（EN/ID/JA/ES/PT）完全ローカライズ。",
            "• ウィジェット & One UI修正: One UIピン留めプレビュー失敗、小サイズでの文字重なり、HUD切替競合を修正し、15秒ごとの自動同期を追加。",
            "• コア安定性 & セキュリティ強化: 画面回転時のタブ状態保持、ShizukuShell/PingProbe/NetworkStabilizer修正、Android 8–9 PNG出力対応、Worker検証強化。"
        )
        "es" -> listOf(
            "• Widget redimensionable (1×1–4×2) y Liquid Glass: 5 diseños adaptativos con 3 estilos (Liquid Glass, Oscuro, Claro), animaciones ripple, estado en vivo y barra de RAM.",
            "• Icono personalizado con recorte interactivo: Elige fotos de tu galería con corrección EXIF, ajusta zoom/posición y fíjalo en tu Pantalla de Inicio y cabecera.",
            "• Tema Slate Clean y sub-pestañas: Diseño más limpio y equilibrado, navegación dividida en sub-pestañas y traducción completa a 5 idiomas (EN, ID, JA, ES, PT).",
            "• Correcciones de widget y One UI: Solucionada la vista previa al fijar en One UI, superposición de texto en tamaños pequeños, condición de carrera al activar HUD y sincronización cada 15 s.",
            "• Estabilidad del núcleo y Worker: Estado de pestañas conservado al rotar, correcciones en ShizukuShell/PingProbe/NetworkStabilizer, exportación PNG en Android 8–9 y seguridad del servidor."
        )
        "pt" -> listOf(
            "• Widget redimensionável (1×1–4×2) e Liquid Glass: 5 layouts responsivos com 3 estilos (Liquid Glass, Escuro, Claro), efeito ripple, status ao vivo e barra de RAM.",
            "• Ícone personalizado com recorte interativo: Escolha fotos da galeria com correção EXIF, ajuste zoom/posição e fixe na Tela Inicial e no cabeçalho do app.",
            "• Tema Slate Clean e sub-abas: Visual mais limpo e equilibrado, navegação por sub-abas e tradução completa para 5 idiomas (EN, ID, JA, ES, PT).",
            "• Correções de widget e One UI: Corrigida prévia ao fixar no One UI, sobreposição de texto em tamanhos compactos, condição de corrida no botão HUD e sincronização a cada 15 s.",
            "• Estabilidade do núcleo e Worker: Estado das abas preservado ao girar, correções no ShizukuShell/PingProbe/NetworkStabilizer, exportação PNG no Android 8–9 e proteção do servidor."
        )
        else -> listOf(
            "• Resizable Home Widget (1×1–4×2) & Liquid Glass: 5 adaptive layouts with 3 live styles (Liquid Glass, Slate Dark, Frosted Light), ripple feedback, status indicator, and RAM bar.",
            "• Custom Gallery Icon & Interactive Cropper: Pick any photo with EXIF orientation fix, pan/pinch/zoom to frame, and pin directly to your Home Screen and app header.",
            "• Slate Clean UI & Sub-Tab Navigation: Balanced two-column cards, focused sub-tabs in Monitor/Apps/Setup, harmonized accents, and full 5-language localization (EN, ID, JA, ES, PT).",
            "• Widget & One UI Fixes: Fixed One UI pin preview failure, small-widget text overlap, HUD toggle race condition, and synced updates across OverlayService, QS Tile, and 15s intervals.",
            "• Core Stability & Worker Hardening: Preserved tab state across rotation, fixed ShizukuShell/PingProbe/NetworkStabilizer edge cases, Android 8–9 PNG export fallback, and API rate limiting."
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
