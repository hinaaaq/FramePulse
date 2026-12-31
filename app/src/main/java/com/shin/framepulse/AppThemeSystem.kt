package com.shin.framepulse

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

enum class AppThemeId {
    CYBER_EMERALD,
    OBSIDIAN_MINIMAL,
    STEAM_SLATE,
    CRIMSON_ESPORTS,
    MIDNIGHT_VIOLET,
    ARCTIC_CYAN,
    SOLAR_GOLD,
    SAKURA_PASTEL_DEV,
    COTTON_CANDY_DEV
}

enum class AppFontId {
    SYSTEM_CLEAN,
    ESPORTS_MONO,
    MINIMAL_SANS,
    CLASSIC_SERIF
}

@Immutable
data class AppThemeSpec(
    val id: AppThemeId,
    val name: String,
    val subtitleId: String,
    val subtitleEn: String,
    val bgDark: Color,
    val cardBg: Color,
    val accent: Color,
    val accentSecondary: Color,
    val iconGlyph: String,
    val isOwnerOnly: Boolean = false,
    val subtitleJa: String = subtitleEn,
    val subtitleEs: String = subtitleEn,
    val subtitlePt: String = subtitleEn
) {
    val subtitle: String
        get() = AppStrings.pick(
            en = subtitleEn,
            id = subtitleId,
            ja = subtitleJa,
            es = subtitleEs,
            pt = subtitlePt
        )

    /** Slightly lifted surface for secondary controls and tracks matching the active theme. */
    val surfaceElevated: Color
        get() = Color(
            red = (cardBg.red + 0.055f).coerceAtMost(1f),
            green = (cardBg.green + 0.055f).coerceAtMost(1f),
            blue = (cardBg.blue + 0.065f).coerceAtMost(1f),
            alpha = 1f
        )

    /** Subtle 1dp border derived from the active theme's card surface so cards never clash. */
    val borderSubtle: Color
        get() = Color(
            red = (cardBg.red + 0.10f).coerceAtMost(1f),
            green = (cardBg.green + 0.11f).coerceAtMost(1f),
            blue = (cardBg.blue + 0.13f).coerceAtMost(1f),
            alpha = 0.78f
        )
}

val LocalAppTheme = staticCompositionLocalOf { AppThemeManager.allThemes.first() }

@Immutable
data class AppFontSpec(
    val id: AppFontId,
    val name: String,
    val fontFamily: FontFamily
)

object AppThemeManager {
    private const val PREF_NAME = "framepulse_theme_prefs"
    private const val KEY_THEME_ID = "selected_theme_id"
    private const val KEY_FONT_ID = "selected_font_id"

    val allFonts = listOf(
        AppFontSpec(AppFontId.SYSTEM_CLEAN, "Clean", FontFamily.Default),
        AppFontSpec(AppFontId.ESPORTS_MONO, "Mono", FontFamily.Monospace),
        AppFontSpec(AppFontId.MINIMAL_SANS, "Sans", FontFamily.SansSerif),
        AppFontSpec(AppFontId.CLASSIC_SERIF, "Serif", FontFamily.Serif)
    )

    val allThemes = listOf(
        AppThemeSpec(
            id = AppThemeId.CYBER_EMERALD,
            name = "Slate Clean",
            subtitleId = "Netral modern untuk harian & game • Gratis",
            subtitleEn = "Modern neutral for daily & gaming • Free",
            subtitleJa = "普段使いとゲーム向けのモダン配色 • 無料",
            subtitleEs = "Neutro moderno para uso diario y juegos • Gratis",
            subtitlePt = "Neutro moderno para uso diário e jogos • Grátis",
            bgDark = Color(0xFF0C0F14),
            cardBg = Color(0xFF141820),
            accent = Color(0xFF60A5FA),
            accentSecondary = Color(0xFF93C5FD),
            iconGlyph = "SC"
        ),
        AppThemeSpec(
            id = AppThemeId.OBSIDIAN_MINIMAL,
            name = "Obsidian Minimal",
            subtitleId = "Hitam monokrom bersih • Gratis",
            subtitleEn = "Clean monochrome dark • Free",
            subtitleJa = "クリーンなモノクロダーク • 無料",
            subtitleEs = "Oscuro monocromático limpio • Gratis",
            subtitlePt = "Escuro monocromático limpo • Grátis",
            bgDark = Color(0xFF0A0A0C),
            cardBg = Color(0xFF16161A),
            accent = Color(0xFFE5E7EB),
            accentSecondary = Color(0xFF9CA3AF),
            iconGlyph = "OB"
        ),
        AppThemeSpec(
            id = AppThemeId.STEAM_SLATE,
            name = "Steam Slate",
            subtitleId = "Biru slate ala handheld • Gratis",
            subtitleEn = "Handheld slate blue • Free",
            subtitleJa = "携帯ゲーム機風スレートブルー • 無料",
            subtitleEs = "Azul pizarra estilo consola portátil • Gratis",
            subtitlePt = "Azul ardósia estilo portátil • Grátis",
            bgDark = Color(0xFF0E141B),
            cardBg = Color(0xFF1B2838),
            accent = Color(0xFF66C0F4),
            accentSecondary = Color(0xFF38BDF8),
            iconGlyph = "SS"
        ),
        AppThemeSpec(
            id = AppThemeId.CRIMSON_ESPORTS,
            name = "Crimson Esports",
            subtitleId = "Merah-oranye kompetitif • Gratis",
            subtitleEn = "Competitive crimson & ember • Free",
            subtitleJa = "競技向けクリムゾン＆アンバー • 無料",
            subtitleEs = "Carmesí competitivo • Gratis",
            subtitlePt = "Carmesim competitivo • Grátis",
            bgDark = Color(0xFF13090C),
            cardBg = Color(0xFF211116),
            accent = Color(0xFFFB7185),
            accentSecondary = Color(0xFFFDBA74),
            iconGlyph = "CE"
        ),
        AppThemeSpec(
            id = AppThemeId.MIDNIGHT_VIOLET,
            name = "Midnight Violet",
            subtitleId = "Ungu neon futuristik • Gratis",
            subtitleEn = "Futuristic neon violet • Free",
            subtitleJa = "近未来ネオンバイオレット • 無料",
            subtitleEs = "Violeta neón futurista • Gratis",
            subtitlePt = "Violeta neon futurista • Grátis",
            bgDark = Color(0xFF0D0A19),
            cardBg = Color(0xFF1A1430),
            accent = Color(0xFFC084FC),
            accentSecondary = Color(0xFF38BDF8),
            iconGlyph = "MV"
        ),
        AppThemeSpec(
            id = AppThemeId.ARCTIC_CYAN,
            name = "Arctic Cyan",
            subtitleId = "Biru es dingin & tajam • Gratis",
            subtitleEn = "Crisp glacial cyan • Free",
            subtitleJa = "シャープな氷河シアン • 無料",
            subtitleEs = "Cian glaciar nítido • Gratis",
            subtitlePt = "Ciano glacial nítido • Grátis",
            bgDark = Color(0xFF07131A),
            cardBg = Color(0xFF0E222E),
            accent = Color(0xFF22D3EE),
            accentSecondary = Color(0xFF60A5FA),
            iconGlyph = "AC"
        ),
        AppThemeSpec(
            id = AppThemeId.SOLAR_GOLD,
            name = "Solar Gold",
            subtitleId = "Emas kontras tinggi • Gratis",
            subtitleEn = "High-contrast solar gold • Free",
            subtitleJa = "高コントラストのソーラーゴールド • 無料",
            subtitleEs = "Oro solar de alto contraste • Gratis",
            subtitlePt = "Ouro solar de alto contraste • Grátis",
            bgDark = Color(0xFF120F07),
            cardBg = Color(0xFF211B0D),
            accent = Color(0xFFFACC15),
            accentSecondary = Color(0xFFF59E0B),
            iconGlyph = "SG"
        ),
        AppThemeSpec(
            id = AppThemeId.SAKURA_PASTEL_DEV,
            name = "Sakura Pastel",
            subtitleId = "Tema Khusus Owner • Soft Pink & Baby Blue",
            subtitleEn = "Owner Exclusive • Soft Pink & Baby Blue",
            subtitleJa = "オーナー専用 • ソフトピンク＆ベビーブルー",
            subtitleEs = "Exclusivo del propietario • Rosa suave y azul claro",
            subtitlePt = "Exclusivo do proprietário • Rosa suave e azul claro",
            bgDark = Color(0xFF1B101A),
            cardBg = Color(0xFF281727),
            accent = Color(0xFFFF85C0),
            accentSecondary = Color(0xFF85D7FF),
            iconGlyph = "SP",
            isOwnerOnly = true
        ),
        AppThemeSpec(
            id = AppThemeId.COTTON_CANDY_DEV,
            name = "Cotton Candy",
            subtitleId = "Tema Khusus Owner • Lavender & Bubblegum",
            subtitleEn = "Owner Exclusive • Lavender & Bubblegum",
            subtitleJa = "オーナー専用 • ラベンダー＆バブルガム",
            subtitleEs = "Exclusivo del propietario • Lavanda y chicle",
            subtitlePt = "Exclusivo do proprietário • Lavanda e chiclete",
            bgDark = Color(0xFF141124),
            cardBg = Color(0xFF211C38),
            accent = Color(0xFFFF9EE2),
            accentSecondary = Color(0xFF7DD3FC),
            iconGlyph = "CC",
            isOwnerOnly = true
        )
    )

    fun loadTheme(context: Context, isOwner: Boolean): AppThemeSpec {
        val saved = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_ID, AppThemeId.CYBER_EMERALD.name)
        val found = allThemes.firstOrNull { it.id.name == saved } ?: allThemes.first()
        if (found.isOwnerOnly && !isOwner) return allThemes.first()
        return found
    }

    fun saveTheme(context: Context, id: AppThemeId) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_ID, id.name)
            .apply()
    }

    fun loadFont(context: Context): AppFontSpec {
        val saved = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FONT_ID, AppFontId.SYSTEM_CLEAN.name)
        return allFonts.firstOrNull { it.id.name == saved } ?: allFonts.first()
    }

    fun saveFont(context: Context, id: AppFontId) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FONT_ID, id.name)
            .apply()
    }
}

@Composable
fun ThemePickerDialog(
    currentTheme: AppThemeSpec,
    isOwner: Boolean,
    onSelect: (AppThemeSpec) -> Unit,
    onFontSelect: (AppFontSpec) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedFont by remember { mutableStateOf(AppThemeManager.loadFont(context)) }
    val visibleThemes = remember(isOwner) {
        AppThemeManager.allThemes.filter { !it.isOwnerOnly || isOwner }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = currentTheme.cardBg)
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, currentTheme.accent.copy(alpha = 0.42f), RoundedCornerShape(20.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniVectorIcon("palette", currentTheme.accent, Modifier.size(18.dp))
                    Text(
                        AppStrings.pick(
                            en = "App Theme & Typography",
                            id = "Tampilan & Tipografi App",
                            ja = "テーマとフォント設定",
                            es = "Tema y Tipografía",
                            pt = "Tema e Tipografia"
                        ),
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        fontFamily = selectedFont.fontFamily
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    AppStrings.pick(
                        en = "Switch global color palettes and font families anytime.",
                        id = "Ubah palet warna global dan gaya huruf kapan saja.",
                        ja = "カラーパレットとフォントをいつでも切り替えられます。",
                        es = "Cambia la paleta de colores y la fuente en cualquier momento.",
                        pt = "Altere a paleta de cores e a fonte a qualquer momento."
                    ),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = selectedFont.fontFamily
                )
                Spacer(Modifier.height(12.dp))

                Text(
                    AppStrings.pick(
                        en = "Font Family",
                        id = "Gaya Font",
                        ja = "フォントスタイル",
                        es = "Familia de Fuente",
                        pt = "Família da Fonte"
                    ),
                    color = currentTheme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    AppThemeManager.allFonts.forEach { font ->
                        val active = font.id == selectedFont.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) currentTheme.accent else currentTheme.surfaceElevated)
                                .border(1.dp, if (active) currentTheme.accent else currentTheme.borderSubtle, RoundedCornerShape(10.dp))
                                .semantics { selected = active }
                                .tactileClickable(pressedScale = 0.96f, role = Role.Button) {
                                    selectedFont = font
                                    AppThemeManager.saveFont(context, font.id)
                                    onFontSelect(font)
                                    Toast.makeText(
                                        context,
                                        AppStrings.pick(
                                            en = "${font.name} font applied",
                                            id = "Font ${font.name} diterapkan",
                                            ja = "フォント ${font.name} を適用しました",
                                            es = "Fuente ${font.name} aplicada",
                                            pt = "Fonte ${font.name} aplicada"
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                font.name,
                                color = if (active) contrastOn(currentTheme.accent) else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                fontFamily = font.fontFamily,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    AppStrings.pick(
                        en = "Global Color Themes",
                        id = "Tema Warna Global",
                        ja = "カラーテーマ",
                        es = "Temas de Color",
                        pt = "Temas de Cores"
                    ),
                    color = currentTheme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleThemes.forEach { theme ->
                        val selected = theme.id == currentTheme.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(theme.cardBg)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) theme.accent else theme.borderSubtle,
                                    shape = RoundedCornerShape(13.dp)
                                )
                                .semantics { this.selected = selected }
                                .tactileClickable(pressedScale = 0.98f, role = Role.Button) {
                                    AppThemeManager.saveTheme(context, theme.id)
                                    onSelect(theme)
                                    Toast.makeText(
                                        context,
                                        AppStrings.pick(
                                            en = "${theme.name} theme applied",
                                            id = "Tema ${theme.name} diterapkan",
                                            ja = "テーマ ${theme.name} を適用しました",
                                            es = "Tema ${theme.name} aplicado",
                                            pt = "Tema ${theme.name} aplicado"
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(theme.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    theme.iconGlyph,
                                    color = contrastOn(theme.accent),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        theme.name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        fontFamily = selectedFont.fontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (theme.isOwnerOnly) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(theme.accent)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                "OWNER",
                                                color = contrastOn(theme.accent),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 8.5.sp
                                            )
                                        }
                                    }
                                }
                                Text(
                                    theme.subtitle,
                                    color = TextSecondary,
                                    fontSize = 10.5.sp,
                                    fontFamily = selectedFont.fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    listOf(theme.bgDark, theme.accent, theme.accentSecondary).forEach { sw ->
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(sw)
                                                .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                        )
                                    }
                                }
                                if (selected) {
                                    Text(
                                        AppStrings.pick(en = "ACTIVE", id = "AKTIF", ja = "有効", es = "ACTIVO", pt = "ATIVO"),
                                        color = theme.accent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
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

@Composable
fun ProHomeCommandHub(
    theme: AppThemeSpec,
    fontFamily: FontFamily,
    str: AppLocaleStrings = AppStrings.forLang(),
    onOpenPresets: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.cardBg)
                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(16.dp))
                    .tactileClickable(role = Role.Button, onClick = onOpenPresets)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniVectorIcon("sliders", theme.accent, Modifier.size(16.dp))
                    Text(
                        str.quickPresetsTitle,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    str.quickPresetsDesc,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = fontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.cardBg)
                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(16.dp))
                    .tactileClickable(role = Role.Button, onClick = onOpenLeaderboard)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniVectorIcon("trophy", theme.accent, Modifier.size(16.dp))
                    Text(
                        str.leaderboardTitle,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    str.leaderboardDesc,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = fontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.cardBg)
                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                    .tactileClickable(role = Role.Button, onClick = onOpenThemes)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniVectorIcon("palette", theme.accent, Modifier.size(15.dp))
                    Text(
                        "${str.themeLabel}: ${theme.name}",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = fontFamily
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(theme.accent)
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.cardBg)
                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                    .tactileClickable(role = Role.Button, onClick = onOpenAbout)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniVectorIcon("info", TextSecondary, Modifier.size(14.dp))
                Text(
                    str.aboutLabel,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    fontFamily = fontFamily
                )
            }
        }
    }
}
