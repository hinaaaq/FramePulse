package com.shin.framepulse

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val isOwnerOnly: Boolean = false
) {
    val subtitle: String
        get() = if (AppStrings.resolveLangCode() == "id") subtitleId else subtitleEn

    /** Slightly lifted surface for nested boxes, buttons, and tracks matching the active theme. */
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
            red = (cardBg.red + 0.12f).coerceAtMost(1f),
            green = (cardBg.green + 0.13f).coerceAtMost(1f),
            blue = (cardBg.blue + 0.15f).coerceAtMost(1f),
            alpha = 0.85f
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
            name = "Cyber Emerald",
            subtitleId = "Standar FramePulse • Gratis",
            subtitleEn = "FramePulse Default • Free",
            bgDark = Color(0xFF090D16),
            cardBg = Color(0xFF111827),
            accent = Color(0xFF10B981),
            accentSecondary = Color(0xFF38BDF8),
            iconGlyph = "FP"
        ),
        AppThemeSpec(
            id = AppThemeId.OBSIDIAN_MINIMAL,
            name = "Obsidian Minimal",
            subtitleId = "Hitam monokrom bersih • Gratis",
            subtitleEn = "Clean monochrome dark • Free",
            bgDark = Color(0xFF0A0A0C),
            cardBg = Color(0xFF16161A),
            accent = Color(0xFFE5E7EB),
            accentSecondary = Color(0xFF9CA3AF),
            iconGlyph = "●"
        ),
        AppThemeSpec(
            id = AppThemeId.STEAM_SLATE,
            name = "Steam Slate",
            subtitleId = "Biru slate ala handheld • Gratis",
            subtitleEn = "Handheld slate blue • Free",
            bgDark = Color(0xFF0E141B),
            cardBg = Color(0xFF1B2838),
            accent = Color(0xFF66C0F4),
            accentSecondary = Color(0xFF1A9FFF),
            iconGlyph = "◈"
        ),
        AppThemeSpec(
            id = AppThemeId.CRIMSON_ESPORTS,
            name = "Crimson Esports",
            subtitleId = "Merah-oranye kompetitif • Gratis",
            subtitleEn = "Competitive crimson & ember • Free",
            bgDark = Color(0xFF13090C),
            cardBg = Color(0xFF211116),
            accent = Color(0xFFF43F5E),
            accentSecondary = Color(0xFFFB923C),
            iconGlyph = "⚡"
        ),
        AppThemeSpec(
            id = AppThemeId.MIDNIGHT_VIOLET,
            name = "Midnight Violet",
            subtitleId = "Ungu neon futuristik • Gratis",
            subtitleEn = "Futuristic neon violet • Free",
            bgDark = Color(0xFF0D0A19),
            cardBg = Color(0xFF1A1430),
            accent = Color(0xFFA855F7),
            accentSecondary = Color(0xFF38BDF8),
            iconGlyph = "◆"
        ),
        AppThemeSpec(
            id = AppThemeId.ARCTIC_CYAN,
            name = "Arctic Cyan",
            subtitleId = "Biru es dingin & tajam • Gratis",
            subtitleEn = "Crisp glacial cyan • Free",
            bgDark = Color(0xFF07131A),
            cardBg = Color(0xFF0E222E),
            accent = Color(0xFF06B6D4),
            accentSecondary = Color(0xFF60A5FA),
            iconGlyph = "❄"
        ),
        AppThemeSpec(
            id = AppThemeId.SOLAR_GOLD,
            name = "Solar Gold",
            subtitleId = "Emas kontras tinggi • Gratis",
            subtitleEn = "High-contrast solar gold • Free",
            bgDark = Color(0xFF120F07),
            cardBg = Color(0xFF211B0D),
            accent = Color(0xFFFACC15),
            accentSecondary = Color(0xFFF59E0B),
            iconGlyph = "★"
        ),
        AppThemeSpec(
            id = AppThemeId.SAKURA_PASTEL_DEV,
            name = "Sakura Pastel ♡",
            subtitleId = "Tema Khusus Owner • Soft Pink & Baby Blue",
            subtitleEn = "Owner Exclusive • Soft Pink & Baby Blue",
            bgDark = Color(0xFF1B101A),
            cardBg = Color(0xFF281727),
            accent = Color(0xFFFF85C0),
            accentSecondary = Color(0xFF85D7FF),
            iconGlyph = "♡",
            isOwnerOnly = true
        ),
        AppThemeSpec(
            id = AppThemeId.COTTON_CANDY_DEV,
            name = "Cotton Candy ♡",
            subtitleId = "Tema Khusus Owner • Lavender & Bubblegum",
            subtitleEn = "Owner Exclusive • Lavender & Bubblegum",
            bgDark = Color(0xFF141124),
            cardBg = Color(0xFF211C38),
            accent = Color(0xFFFF9EE2),
            accentSecondary = Color(0xFF7DD3FC),
            iconGlyph = "✦",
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
    val isId = AppStrings.resolveLangCode() == "id"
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
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniVectorIcon("palette", currentTheme.accent, Modifier.size(18.dp))
                    Text(
                        if (isId) "Tampilan & Tipografi App" else "App Theme & Typography",
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        fontFamily = selectedFont.fontFamily
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    if (isId) "Semua tema warna & gaya huruf 100% gratis untuk semua pengguna."
                    else "All color themes & font families are 100% unlocked for free.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = selectedFont.fontFamily
                )
                Spacer(Modifier.height(12.dp))

                Text(
                    if (isId) "GAYA FONT" else "FONT FAMILY",
                    color = currentTheme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    AppThemeManager.allFonts.forEach { font ->
                        val active = font.id == selectedFont.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) currentTheme.accent else currentTheme.surfaceElevated)
                                .border(1.dp, if (active) currentTheme.accent else currentTheme.borderSubtle, RoundedCornerShape(10.dp))
                                .tactileClickable(pressedScale = 0.96f) {
                                    selectedFont = font
                                    AppThemeManager.saveFont(context, font.id)
                                    onFontSelect(font)
                                    Toast.makeText(
                                        context,
                                        if (isId) "Font ${font.name} diterapkan!" else "${font.name} font applied!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                font.name,
                                color = if (active) Color.Black else TextPrimary,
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
                    if (isId) "TEMA WARNA GLOBAL" else "GLOBAL COLOR THEMES",
                    color = currentTheme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = visibleThemes, key = { it.id.name }) { theme ->
                        val selected = theme.id == currentTheme.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(theme.cardBg)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) theme.accent else theme.borderSubtle,
                                    shape = RoundedCornerShape(13.dp)
                                )
                                .tactileClickable(pressedScale = 0.98f) {
                                    AppThemeManager.saveTheme(context, theme.id)
                                    onSelect(theme)
                                    Toast.makeText(
                                        context,
                                        if (isId) "Tema ${theme.name} diterapkan!" else "${theme.name} theme applied!",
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
                                    .background(Brush.linearGradient(listOf(theme.accent, theme.accentSecondary))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(theme.iconGlyph, color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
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
                                                .background(Brush.horizontalGradient(listOf(theme.accent, theme.accentSecondary)))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text("OWNER", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 8.5.sp)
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
                                    Text(if (isId) "AKTIF" else "ACTIVE", color = theme.accent, fontWeight = FontWeight.ExtraBold, fontSize = 9.5.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isId) "Tutup" else "Close", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ProHomeCommandHub(
    theme: AppThemeSpec,
    fontFamily: FontFamily,
    onOpenPresets: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val isId = AppStrings.resolveLangCode() == "id"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.cardBg)
                    .background(
                        Brush.verticalGradient(
                            listOf(theme.accent.copy(alpha = 0.12f), Color.Transparent)
                        )
                    )
                    .border(1.dp, theme.accent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                    .tactileClickable(onClick = onOpenPresets)
                    .padding(13.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        MiniVectorIcon("sliders", theme.accent, Modifier.size(14.dp))
                    }
                    Text(
                        if (isId) "Preset Game" else "Game Presets",
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isId) "Profil 1-tap Valorant, MLBB, PUBG" else "1-tap profiles for Valorant, MLBB, PUBG",
                    color = TextSecondary,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    fontFamily = fontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.cardBg)
                    .background(
                        Brush.verticalGradient(
                            listOf(theme.accentSecondary.copy(alpha = 0.12f), Color.Transparent)
                        )
                    )
                    .border(1.dp, theme.accentSecondary.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                    .tactileClickable(onClick = onOpenLeaderboard)
                    .padding(13.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.accentSecondary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        MiniVectorIcon("trophy", theme.accentSecondary, Modifier.size(14.dp))
                    }
                    Text(
                        "Leaderboard",
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isId) "Rank Global & Flex Card" else "Global Rank & Flex Card",
                    color = TextSecondary,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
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
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.cardBg)
                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                    .tactileClickable(onClick = onOpenThemes)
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
                        "${if (isId) "Tema" else "Theme"}: ${theme.name}",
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
                        .background(Brush.linearGradient(listOf(theme.accent, theme.accentSecondary)))
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.cardBg)
                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                    .tactileClickable(onClick = onOpenAbout)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniVectorIcon("info", TextSecondary, Modifier.size(14.dp))
                Text(
                    if (isId) "Info" else "About",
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
