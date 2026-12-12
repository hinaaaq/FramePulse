package com.shin.framepulse

import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

val BgObsidian = Color(0xFF050811)
val TopBarSurface = Color(0xFF080E1B)
val CardSurface = Color(0xFF0D1526)
val CardSurfaceHigh = Color(0xFF131E35)
val CardBorder = Color(0xFF1D2C47)
val CyberCyan = Color(0xFF38BDF8)
val EmeraldNeon = Color(0xFF10B981)
val CrimsonAccent = Color(0xFFF43F5E)
val AmberVolt = Color(0xFFFBBF24)
val VioletHyper = Color(0xFFA855F7)
val PurpleGpu = Color(0xFFC084FC)
val PinkRam = Color(0xFFF472B6)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

/** Returns high-contrast foreground color (ink or white) for any accent/surface background. */
fun contrastOn(bg: Color): Color = if (bg.luminance() > 0.36f) Color(0xFF060A12) else Color(0xFFF8FAFC)

fun buildFramePulseTypography(baseFont: FontFamily = FontFamily.SansSerif): Typography = Typography(
    titleLarge = TextStyle(
        fontFamily = baseFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = baseFont,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = baseFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
)

val FramePulseTypography = buildFramePulseTypography()

@Suppress("ModifierParameter")
@Composable
fun FramePulseLogoMark(accent: Color, modifier: Modifier = Modifier.size(34.dp)) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val iconRev = AppIconManager.iconRevision
    val customBmp = remember(iconRev) { AppIconManager.loadCustomBitmap(context) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(theme.surfaceElevated)
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (customBmp != null && !customBmp.isRecycled) {
            Image(
                bitmap = customBmp.asImageBitmap(),
                contentDescription = "FramePulse Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = accent.copy(alpha = 0.75f),
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = Size(w * 0.84f, h * 0.84f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
            )
            val pulse = Path().apply {
                moveTo(w * 0.20f, h * 0.54f)
                lineTo(w * 0.34f, h * 0.54f)
                lineTo(w * 0.44f, h * 0.28f)
                lineTo(w * 0.55f, h * 0.74f)
                lineTo(w * 0.65f, h * 0.43f)
                lineTo(w * 0.72f, h * 0.54f)
                lineTo(w * 0.82f, h * 0.54f)
            }
            drawPath(
                path = pulse,
                color = accent,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        }
    }
}

@Composable
fun SegmentedSubTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    val theme = LocalAppTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(theme.cardBg)
            .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val pillBg by animateColorAsState(
                targetValue = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "subtab_bg"
            )
            val pillBorder by animateColorAsState(
                targetValue = if (selected) accent.copy(alpha = 0.42f) else Color.Transparent,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "subtab_border"
            )
            val textCol by animateColorAsState(
                targetValue = if (selected) accent else TextSecondary,
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "subtab_txt"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(pillBg)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = pillBorder,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .tactileClickable(pressedScale = 0.96f) { onSelect(idx) }
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = textCol,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Emil Kowalski-inspired tactile spring press feedback:
 * subtle 0.97f compression on press with fast, critically-damped recovery.
 */
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 620f
        ),
        label = "tactile_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Unspecified,
    accentGlow: Color? = null,
    fillHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalAppTheme.current
    val resolvedBorder = if (borderColor == Color.Unspecified || borderColor == CardBorder) {
        theme.borderSubtle
    } else {
        borderColor
    }
    val surfaceMod = if (fillHeight) modifier.fillMaxWidth().fillMaxHeight() else modifier.fillMaxWidth()
    val outerMod = if (fillHeight) Modifier.fillMaxWidth().fillMaxHeight() else Modifier.fillMaxWidth()
    Surface(
        modifier = surfaceMod,
        shape = RoundedCornerShape(16.dp),
        color = theme.cardBg,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Column(modifier = outerMod) {
            if (accentGlow != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    accentGlow.copy(alpha = 0.75f),
                                    accentGlow.copy(alpha = 0.18f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            Column(
                modifier = (if (fillHeight) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth())
                    .padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun SectionTitle(
    title: String,
    badge: String? = null,
    accent: Color = CyberCyan,
    iconType: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconType != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    MiniVectorIcon(type = iconType, tint = accent, modifier = Modifier.size(15.dp))
                }
                Spacer(Modifier.width(9.dp))
            }
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badge != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(accent.copy(alpha = 0.11f))
                    .border(0.8.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(7.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badge,
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusDotPill(label: String, color: Color, pulsing: Boolean = false) {
    val dotAlphaState = if (pulsing) {
        val infinite = rememberInfiniteTransition(label = "dot_pulse")
        infinite.animateFloat(
            initialValue = 0.32f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
    } else {
        null
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.32f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer {
                    // Deferred to GPU/RenderThread — zero recompositions per second at 90Hz!
                    alpha = dotAlphaState?.value ?: 1f
                }
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Suppress("ModifierParameter")
@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    accent: Color = CyberCyan,
    swatchColor: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    val transition = updateTransition(targetState = selected, label = "pill_chip")
    val bgState = transition.animateColor(
        transitionSpec = { tween(160, easing = FastOutSlowInEasing) },
        label = "chip_bg"
    ) { isSelected ->
        if (isSelected) accent.copy(alpha = 0.18f) else theme.bgDark.copy(alpha = 0.72f)
    }
    val borderState = transition.animateColor(
        transitionSpec = { tween(160, easing = FastOutSlowInEasing) },
        label = "chip_border"
    ) { isSelected ->
        if (isSelected) accent.copy(alpha = 0.85f) else theme.borderSubtle
    }
    val txtColor by transition.animateColor(
        transitionSpec = { tween(160, easing = FastOutSlowInEasing) },
        label = "chip_txt"
    ) { isSelected ->
        if (isSelected) accent else TextSecondary
    }
    val shape = RoundedCornerShape(11.dp)

    Row(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(shape)
            .drawBehind {
                val r = 11.dp.toPx()
                val cr = CornerRadius(r, r)
                val sw = 1.dp.toPx()
                drawRoundRect(color = bgState.value, cornerRadius = cr)
                drawRoundRect(
                    color = borderState.value,
                    topLeft = Offset(sw * 0.5f, sw * 0.5f),
                    size = Size((size.width - sw).coerceAtLeast(0f), (size.height - sw).coerceAtLeast(0f)),
                    cornerRadius = cr,
                    style = Stroke(width = sw)
                )
            }
            .tactileClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (swatchColor != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = txtColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SmoothMetricBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 5.5.dp
) {
    val theme = LocalAppTheme.current
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 240f
        ),
        label = "metric_bar"
    )
    // Pure Draw-phase rendering: zero Measure/Layout passes across all 11 live bars on Monitor tab!
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val r = CornerRadius(h * 0.5f, h * 0.5f)
        drawRoundRect(
            color = theme.surfaceElevated,
            size = size,
            cornerRadius = r
        )
        val frac = animatedProgressState.value.coerceIn(0f, 1f)
        val fillW = (w * frac).coerceIn(0f, w)
        if (fillW > 1f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(color.copy(alpha = 0.72f), color),
                    startX = 0f,
                    endX = fillW
                ),
                size = Size(fillW.coerceAtLeast(h.coerceAtMost(w)), h),
                cornerRadius = r
            )
        }
    }
}

@Suppress("ModifierParameter")
@Composable
fun ComposeSparkline(
    points: List<Int>,
    accent: Color,
    maxScaleFps: Int = 90,
    graphHeight: Dp = 74.dp,
    showLabels: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeMax = maxScaleFps.coerceIn(60, 144)
    val refFps = if (safeMax <= 65) 30 else 60

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(graphHeight)) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val padY = 6f
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(0f, padY),
                end = Offset(w, padY),
                strokeWidth = 1.dp.toPx()
            )
            val yRef = h - ((refFps / safeMax.toFloat()) * (h - padY * 2f)) - padY
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(0f, yRef),
                end = Offset(w, yRef),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            if (points.size < 2) return@Canvas

            val strokePath = Path()
            val fillPath = Path()
            val stepX = (w - 10f) / (points.size - 1).coerceAtLeast(1)
            var prevX = 0f
            var prevY = h

            points.forEachIndexed { i, raw ->
                val clamped = raw.coerceIn(0, safeMax)
                val x = i * stepX + 2f
                val y = h - ((clamped / safeMax.toFloat()) * (h - padY * 2f)) - padY
                if (i == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    val midX = (prevX + x) * 0.5f
                    strokePath.cubicTo(midX, prevY, midX, y, x, y)
                    fillPath.cubicTo(midX, prevY, midX, y, x, y)
                }
                prevX = x
                prevY = y
                if (i == points.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.34f), Color.Transparent)
                )
            )
            drawPath(
                path = strokePath,
                color = accent.copy(alpha = 0.28f),
                style = Stroke(
                    width = 5.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                path = strokePath,
                color = accent,
                style = Stroke(
                    width = 2.3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawCircle(
                color = accent.copy(alpha = 0.35f),
                radius = 6.dp.toPx(),
                center = Offset(prevX, prevY)
            )
            drawCircle(
                color = accent,
                radius = 3.dp.toPx(),
                center = Offset(prevX, prevY)
            )
        }

        if (showLabels) {
            Text(
                text = "${safeMax}Hz",
                color = TextMuted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.align(Alignment.TopEnd)
            )
            Text(
                text = "$refFps",
                color = TextMuted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.align(Alignment.CenterStart)
            )
        }
    }
}

@Composable
fun HudLivePreviewBox(
    telemetry: TelemetryData,
    fpsHistory: List<Int>,
    layoutMode: String,
    hudStyle: String,
    fontStyle: String,
    accent: Color,
    bgAlpha: Int,
    textSizeSp: Float,
    showHudGraph: Boolean,
    sFps: Boolean,
    sFrameTime: Boolean,
    sCpu: Boolean,
    sClock: Boolean,
    sGpu: Boolean,
    sRam: Boolean,
    sTemp: Boolean,
    sBatt: Boolean,
    sWatt: Boolean,
    sNet: Boolean,
    maxScaleFps: Int,
    sPing: Boolean = false
) {
    val effectiveAlpha = if (hudStyle == Prefs.STYLE_MINIMAL) 0f else bgAlpha / 255f
    val corner = when (hudStyle) {
        Prefs.STYLE_PILL -> 99.dp
        Prefs.STYLE_DECK -> 12.dp
        Prefs.STYLE_MINIMAL -> 0.dp
        else -> 11.dp
    }
    val hPad = when (hudStyle) {
        Prefs.STYLE_PILL -> 12.dp
        Prefs.STYLE_DECK -> 10.dp
        Prefs.STYLE_MINIMAL -> 4.dp
        else -> 9.dp
    }
    val vPad = when (hudStyle) {
        Prefs.STYLE_MINIMAL -> 2.dp
        Prefs.STYLE_DECK -> 7.dp
        else -> 6.dp
    }

    val previewFontFamily = when (fontStyle) {
        Prefs.FONT_SPORT, Prefs.FONT_CLEAN -> FontFamily.SansSerif
        else -> FontFamily.Monospace
    }
    val previewWeight = if (fontStyle == Prefs.FONT_TECH) FontWeight.Normal else FontWeight.Bold

    val fpsColor = when {
        telemetry.fps >= 50 -> Color(0xFF22C55E)
        telemetry.fps >= 30 -> Color(0xFFFACC15)
        else -> Color(0xFFEF4444)
    }

    val theme = LocalAppTheme.current
    val entries = buildList {
        if (layoutMode == Prefs.LAYOUT_MINI) {
            if (sFps) add(Triple("", "${telemetry.fps}FPS", fpsColor))
            if (sTemp) add(Triple("", String.format(Locale.US, "%.1f°", telemetry.batteryTempC), accent))
            if (sCpu) add(Triple("C ", "${telemetry.cpuLoadPercent}%", TextPrimary))
            if (sGpu && telemetry.gpuLoadPercent != null) add(Triple("G ", "${telemetry.gpuLoadPercent}%", PurpleGpu))
            if (sBatt) add(Triple("", "${telemetry.batteryPercent}%", EmeraldNeon))
            if (sPing) {
                val pCol = when {
                    telemetry.pingMs < 0 -> TextSecondary
                    telemetry.pingMs <= 60 -> Color(0xFF22C55E)
                    telemetry.pingMs <= 120 -> Color(0xFFFACC15)
                    else -> Color(0xFFEF4444)
                }
                add(Triple("", if (telemetry.pingMs >= 0) "${telemetry.pingMs}ms" else "--", pCol))
            }
        } else {
            if (sFps) {
                val lowPart = if (telemetry.isTrueGameFps && telemetry.onePercentLowFps > 0 && sFrameTime) {
                    " (${telemetry.onePercentLowFps})"
                } else ""
                val ft = if (sFrameTime && telemetry.frameTimeMs > 0f) String.format(Locale.US, " %.1fms", telemetry.frameTimeMs) else ""
                add(Triple("FPS ", "${telemetry.fps}$lowPart$ft", fpsColor))
            }
            if (sCpu) add(Triple("CPU ", "${telemetry.cpuLoadPercent}%", TextPrimary))
            if (sClock) add(Triple("CLK ", String.format(Locale.US, "%.2fG", telemetry.cpuMaxGhz), Color(0xFFCBD5E1)))
            if (sGpu) add(Triple("GPU ", telemetry.gpuLoadPercent?.let { "$it%" } ?: "N/A", PurpleGpu))
            if (sRam) add(Triple("RAM ", String.format(Locale.US, "%.1fG", telemetry.ramUsedGb), PinkRam))
            if (sTemp) add(Triple("TMP ", String.format(Locale.US, "%.1f°C", telemetry.batteryTempC), accent))
            if (sBatt) add(Triple("BAT ", "${telemetry.batteryPercent}%", EmeraldNeon))
            if (sWatt) {
                val sign = if (telemetry.isCharging) "+" else "-"
                add(Triple("PWR ", String.format(Locale.US, "%s%.1fW", sign, telemetry.powerWatts), if (telemetry.isCharging) EmeraldNeon else AmberVolt))
            }
            if (sNet) add(Triple("NET ", "↓${telemetry.netDownKbps.toInt()}K", EmeraldNeon))
            if (sPing) add(Triple("PING ", if (telemetry.pingMs >= 0) "${telemetry.pingMs}ms ±${telemetry.jitterMs.coerceAtLeast(0)}" else "--", EmeraldNeon))
        }
    }.ifEmpty { listOf(Triple("FPS ", "${telemetry.fps}", fpsColor)) }

    val separator = if (layoutMode == Prefs.LAYOUT_VERTICAL) "\n" else "  ·  "
    val textShadow = if (effectiveAlpha <= 0.08f) Shadow(Color.Black, Offset(1.5f, 1.5f), 4.5f) else null

    val annotated = buildAnnotatedString {
        entries.forEachIndexed { idx, (lbl, txt, col) ->
            if (lbl.isNotEmpty()) {
                withStyle(SpanStyle(color = TextSecondary, fontSize = (textSizeSp * 0.84f).sp, shadow = textShadow)) {
                    append(lbl)
                }
            }
            withStyle(SpanStyle(color = col, fontWeight = previewWeight, shadow = textShadow)) {
                append(txt)
            }
            if (idx < entries.lastIndex) {
                withStyle(SpanStyle(color = TextSecondary.copy(alpha = 0.45f))) {
                    append(separator)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A1426), Color(0xFF132238), Color(0xFF080F1E))
                )
            )
            .border(1.dp, theme.borderSubtle, RoundedCornerShape(14.dp))
    ) {
        // Subtle simulated tactical game-backdrop grid
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 22.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.035f), Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.035f), Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(corner))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0B1222).copy(alpha = effectiveAlpha),
                                Color(0xFF050912).copy(alpha = effectiveAlpha)
                            )
                        )
                    )
                    .border(
                        width = if (effectiveAlpha > 0.08f) 1.dp else 0.dp,
                        color = if (effectiveAlpha > 0.08f) accent.copy(alpha = effectiveAlpha * 0.6f) else Color.Transparent,
                        shape = RoundedCornerShape(corner)
                    )
                    .padding(horizontal = hPad, vertical = vPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if ((hudStyle == Prefs.STYLE_GLASS || hudStyle == Prefs.STYLE_DECK) && effectiveAlpha > 0.08f) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent)
                    )
                    Spacer(Modifier.width(7.dp))
                }
                if (hudStyle == Prefs.STYLE_PILL) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(EmeraldNeon)
                    )
                    Spacer(Modifier.width(6.dp))
                }

                Column {
                    if (hudStyle == Prefs.STYLE_DECK) {
                        Text(
                            text = "FRAMEPULSE • SURFACEFLINGER",
                            color = accent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .height(1.dp)
                                .background(TextSecondary.copy(alpha = 0.22f))
                        )
                        Spacer(Modifier.height(3.dp))
                    }
                    Text(
                        text = annotated,
                        fontSize = textSizeSp.sp,
                        fontFamily = previewFontFamily,
                        lineHeight = (textSizeSp * 1.28f).sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    if (showHudGraph && layoutMode != Prefs.LAYOUT_MINI && hudStyle != Prefs.STYLE_PILL) {
                        Spacer(Modifier.height(4.dp))
                        val previewPts = if (fpsHistory.size >= 2) fpsHistory else listOf(58, 60, 59, 60, 57, 60, 60, 59)
                        ComposeSparkline(
                            points = previewPts,
                            accent = accent,
                            maxScaleFps = maxScaleFps,
                            graphHeight = 24.dp,
                            showLabels = false,
                            modifier = Modifier.width(156.dp)
                        )
                    }
                }
            }
        }
    }
}

@Suppress("ModifierParameter")
@Composable
fun MiniVectorIcon(type: String, tint: Color, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.8.dp.toPx()
        when (type) {
            "bolt" -> {
                val p = Path().apply {
                    moveTo(w * 0.56f, h * 0.08f)
                    lineTo(w * 0.20f, h * 0.56f)
                    lineTo(w * 0.50f, h * 0.56f)
                    lineTo(w * 0.44f, h * 0.92f)
                    lineTo(w * 0.80f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.44f)
                    close()
                }
                drawPath(p, color = tint)
            }
            "pulse" -> {
                val p = Path().apply {
                    moveTo(w * 0.06f, h * 0.55f)
                    lineTo(w * 0.28f, h * 0.55f)
                    lineTo(w * 0.42f, h * 0.16f)
                    lineTo(w * 0.58f, h * 0.84f)
                    lineTo(w * 0.72f, h * 0.42f)
                    lineTo(w * 0.84f, h * 0.55f)
                    lineTo(w * 0.94f, h * 0.55f)
                }
                drawPath(p, color = tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "record" -> {
                drawCircle(tint.copy(alpha = 0.3f), radius = w * 0.44f)
                drawCircle(tint, radius = w * 0.24f)
            }
            "cpu" -> {
                val pSw = sw * 0.88f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
                    style = Stroke(sw)
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.28f),
                    topLeft = Offset(w * 0.38f, h * 0.38f),
                    size = Size(w * 0.24f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.38f, h * 0.38f),
                    size = Size(w * 0.24f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = Stroke(pSw * 0.8f)
                )
                listOf(0.38f, 0.62f).forEach { f ->
                    drawLine(tint, Offset(w * f, h * 0.09f), Offset(w * f, h * 0.22f), strokeWidth = pSw, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * f, h * 0.78f), Offset(w * f, h * 0.91f), strokeWidth = pSw, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.09f, h * f), Offset(w * 0.22f, h * f), strokeWidth = pSw, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.78f, h * f), Offset(w * 0.91f, h * f), strokeWidth = pSw, cap = StrokeCap.Round)
                }
            }
            "device" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.10f),
                    size = Size(w * 0.52f, h * 0.80f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = Stroke(sw)
                )
                drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.42f, h * 0.22f), Offset(w * 0.58f, h * 0.22f), strokeWidth = sw * 0.8f, cap = StrokeCap.Round)
                val chk = Path().apply {
                    moveTo(w * 0.38f, h * 0.54f)
                    lineTo(w * 0.47f, h * 0.63f)
                    lineTo(w * 0.63f, h * 0.44f)
                }
                drawPath(chk, color = tint, style = Stroke(sw * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "temp" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.37f, h * 0.10f),
                    size = Size(w * 0.26f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
                    style = Stroke(sw * 0.92f)
                )
                drawCircle(tint.copy(alpha = 0.24f), radius = w * 0.23f, center = Offset(w * 0.50f, h * 0.73f))
                drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.73f), style = Stroke(sw * 0.92f))
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.73f))
                drawLine(tint, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.68f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
            }
            "ram" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.24f),
                    size = Size(w * 0.80f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = Stroke(sw)
                )
                listOf(0.24f, 0.44f, 0.64f).forEach { x ->
                    drawRoundRect(
                        color = tint.copy(alpha = 0.35f),
                        topLeft = Offset(w * x, h * 0.36f),
                        size = Size(w * 0.12f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                    )
                }
                listOf(0.24f, 0.40f, 0.60f, 0.76f).forEach { x ->
                    drawLine(tint, Offset(w * x, h * 0.72f), Offset(w * x, h * 0.86f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                }
            }
            "net" -> {
                val up = Path().apply {
                    moveTo(w * 0.32f, h * 0.78f)
                    lineTo(w * 0.32f, h * 0.22f)
                    moveTo(w * 0.16f, h * 0.38f)
                    lineTo(w * 0.32f, h * 0.22f)
                    lineTo(w * 0.48f, h * 0.38f)
                }
                val dn = Path().apply {
                    moveTo(w * 0.68f, h * 0.22f)
                    lineTo(w * 0.68f, h * 0.78f)
                    moveTo(w * 0.52f, h * 0.62f)
                    lineTo(w * 0.68f, h * 0.78f)
                    lineTo(w * 0.84f, h * 0.62f)
                }
                drawPath(up, color = tint.copy(alpha = 0.65f), style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(dn, color = tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "wifi" -> {
                // Lucide-style Wi-Fi arcs
                drawArc(
                    color = tint.copy(alpha = 0.45f),
                    startAngle = 225f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.06f, h * 0.16f),
                    size = Size(w * 0.88f, h * 0.88f),
                    style = Stroke(sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint.copy(alpha = 0.78f),
                    startAngle = 225f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.36f),
                    size = Size(w * 0.52f, h * 0.52f),
                    style = Stroke(sw, cap = StrokeCap.Round)
                )
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.78f))
            }
            "gamepad" -> {
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.30f)
                    lineTo(w * 0.78f, h * 0.30f)
                    cubicTo(w * 0.96f, h * 0.30f, w * 0.98f, h * 0.80f, w * 0.84f, h * 0.80f)
                    cubicTo(w * 0.74f, h * 0.80f, w * 0.70f, h * 0.65f, w * 0.62f, h * 0.65f)
                    lineTo(w * 0.38f, h * 0.65f)
                    cubicTo(w * 0.30f, h * 0.65f, w * 0.26f, h * 0.80f, w * 0.16f, h * 0.80f)
                    cubicTo(w * 0.02f, h * 0.80f, w * 0.04f, h * 0.30f, w * 0.22f, h * 0.30f)
                    close()
                }
                drawPath(body, color = tint, style = Stroke(sw, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.27f, h * 0.48f), Offset(w * 0.43f, h * 0.48f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.35f, h * 0.40f), Offset(w * 0.35f, h * 0.56f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.05f, center = Offset(w * 0.65f, h * 0.45f))
                drawCircle(tint, radius = w * 0.05f, center = Offset(w * 0.74f, h * 0.54f))
            }
            "play" -> {
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.50f)
                    lineTo(w * 0.26f, h * 0.84f)
                    close()
                }
                drawPath(p, color = tint)
            }
            "trophy" -> {
                val cup = Path().apply {
                    moveTo(w * 0.28f, h * 0.16f)
                    lineTo(w * 0.72f, h * 0.16f)
                    lineTo(w * 0.68f, h * 0.48f)
                    cubicTo(w * 0.66f, h * 0.60f, w * 0.58f, h * 0.66f, w * 0.50f, h * 0.66f)
                    cubicTo(w * 0.42f, h * 0.66f, w * 0.34f, h * 0.60f, w * 0.32f, h * 0.48f)
                    close()
                }
                drawPath(cup, color = tint.copy(alpha = 0.16f))
                drawPath(cup, color = tint, style = Stroke(sw * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val leftHandle = Path().apply {
                    moveTo(w * 0.28f, h * 0.24f)
                    cubicTo(w * 0.12f, h * 0.24f, w * 0.12f, h * 0.46f, w * 0.30f, h * 0.46f)
                }
                val rightHandle = Path().apply {
                    moveTo(w * 0.72f, h * 0.24f)
                    cubicTo(w * 0.88f, h * 0.24f, w * 0.88f, h * 0.46f, w * 0.70f, h * 0.46f)
                }
                drawPath(leftHandle, color = tint, style = Stroke(sw * 0.85f, cap = StrokeCap.Round))
                drawPath(rightHandle, color = tint, style = Stroke(sw * 0.85f, cap = StrokeCap.Round))
                drawLine(tint, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.84f), strokeWidth = sw * 0.95f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.84f), Offset(w * 0.68f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            "palette" -> {
                drawCircle(tint.copy(alpha = 0.22f), radius = w * 0.24f, center = Offset(w * 0.36f, h * 0.40f))
                drawCircle(tint, radius = w * 0.24f, center = Offset(w * 0.36f, h * 0.40f), style = Stroke(sw * 0.9f))
                drawCircle(tint.copy(alpha = 0.22f), radius = w * 0.24f, center = Offset(w * 0.64f, h * 0.40f))
                drawCircle(tint, radius = w * 0.24f, center = Offset(w * 0.64f, h * 0.40f), style = Stroke(sw * 0.9f))
                drawCircle(tint.copy(alpha = 0.32f), radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.64f))
                drawCircle(tint, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.64f), style = Stroke(sw * 0.9f))
            }
            "sliders" -> {
                val ys = listOf(0.26f, 0.50f, 0.74f)
                val xs = listOf(0.36f, 0.66f, 0.46f)
                ys.forEachIndexed { idx, yf ->
                    val y = h * yf
                    val x = w * xs[idx]
                    drawLine(tint.copy(alpha = 0.45f), Offset(w * 0.12f, y), Offset(w * 0.88f, y), strokeWidth = sw * 0.8f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.12f, y), Offset(x, y), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                    drawCircle(tint, radius = w * 0.105f, center = Offset(x, y))
                }
            }
            "info" -> {
                drawCircle(tint, radius = w * 0.38f, style = Stroke(sw))
                drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.34f))
                drawLine(tint, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.50f, h * 0.68f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            "shield" -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.25f)
                    lineTo(w * 0.84f, h * 0.52f)
                    cubicTo(w * 0.84f, h * 0.74f, w * 0.66f, h * 0.85f, w * 0.50f, h * 0.90f)
                    cubicTo(w * 0.34f, h * 0.85f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.52f)
                    lineTo(w * 0.16f, h * 0.25f)
                    close()
                }
                drawPath(shield, color = tint, style = Stroke(sw, join = StrokeJoin.Round))
            }
            else -> {
                // shield / studio default
                drawCircle(tint, radius = w * 0.34f, style = Stroke(sw))
                drawCircle(tint, radius = w * 0.12f)
            }
        }
    }
}

@Suppress("ModifierParameter")
@Composable
fun NavVectorIcon(index: Int, tint: Color, selected: Boolean = false, modifier: Modifier = Modifier.size(21.dp)) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "nav_icon_scale"
    )
    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = iconScale
            scaleY = iconScale
        }
    ) {
        val w = size.width
        val h = size.height
        val sw = (if (selected) 2.2f else 1.8f).dp.toPx()
        when (index) {
            0 -> {
                // Pulse Wave (Monitor)
                if (selected) {
                    drawCircle(tint.copy(alpha = 0.16f), radius = w * 0.48f)
                }
                val p = Path().apply {
                    moveTo(w * 0.08f, h * 0.55f)
                    lineTo(w * 0.28f, h * 0.55f)
                    lineTo(w * 0.42f, h * 0.18f)
                    lineTo(w * 0.58f, h * 0.84f)
                    lineTo(w * 0.72f, h * 0.42f)
                    lineTo(w * 0.82f, h * 0.55f)
                    lineTo(w * 0.94f, h * 0.55f)
                }
                drawPath(p, color = tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            1 -> {
                // HUD Sliders (Studio)
                val ys = listOf(0.26f, 0.52f, 0.78f)
                val knobs = listOf(0.35f, 0.70f, 0.45f)
                ys.forEachIndexed { idx, yf ->
                    val y = h * yf
                    drawLine(tint.copy(alpha = if (selected) 0.55f else 0.7f), Offset(w * 0.1f, y), Offset(w * 0.9f, y), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                    drawCircle(tint, radius = w * (if (selected) 0.13f else 0.10f), center = Offset(w * knobs[idx], y))
                }
            }
            2 -> {
                // CPU Chip (Sensors)
                if (selected) {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.22f),
                        topLeft = Offset(w * 0.24f, h * 0.24f),
                        size = Size(w * 0.52f, h * 0.52f),
                        cornerRadius = CornerRadius(w * 0.1f, w * 0.1f)
                    )
                }
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
                    style = Stroke(sw)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.40f, h * 0.40f),
                    size = Size(w * 0.20f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                val pins = listOf(0.38f, 0.62f)
                pins.forEach { f ->
                    drawLine(tint, Offset(w * f, h * 0.08f), Offset(w * f, h * 0.22f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * f, h * 0.78f), Offset(w * f, h * 0.92f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.08f, h * f), Offset(w * 0.22f, h * f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.78f, h * f), Offset(w * 0.92f, h * f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                }
            }
            4 -> {
                // Gamepad (Games launcher)
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.32f)
                    lineTo(w * 0.78f, h * 0.32f)
                    cubicTo(w * 0.96f, h * 0.32f, w * 0.98f, h * 0.80f, w * 0.84f, h * 0.80f)
                    cubicTo(w * 0.74f, h * 0.80f, w * 0.70f, h * 0.66f, w * 0.62f, h * 0.66f)
                    lineTo(w * 0.38f, h * 0.66f)
                    cubicTo(w * 0.30f, h * 0.66f, w * 0.26f, h * 0.80f, w * 0.16f, h * 0.80f)
                    cubicTo(w * 0.02f, h * 0.80f, w * 0.04f, h * 0.32f, w * 0.22f, h * 0.32f)
                    close()
                }
                if (selected) drawPath(body, color = tint.copy(alpha = 0.2f))
                drawPath(body, color = tint, style = Stroke(sw, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.27f, h * 0.49f), Offset(w * 0.43f, h * 0.49f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.35f, h * 0.41f), Offset(w * 0.35f, h * 0.57f), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.63f, h * 0.45f))
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.73f, h * 0.54f))
            }
            else -> {
                // Shield / Diagnostics (Setup)
                val shield = Path().apply {
                    moveTo(w * 0.5f, h * 0.10f)
                    lineTo(w * 0.84f, h * 0.24f)
                    lineTo(w * 0.84f, h * 0.52f)
                    cubicTo(w * 0.84f, h * 0.74f, w * 0.66f, h * 0.86f, w * 0.5f, h * 0.92f)
                    cubicTo(w * 0.34f, h * 0.86f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.52f)
                    lineTo(w * 0.16f, h * 0.24f)
                    close()
                }
                if (selected) {
                    drawPath(shield, color = tint.copy(alpha = 0.2f))
                }
                drawPath(shield, color = tint, style = Stroke(sw, join = StrokeJoin.Round))
                val check = Path().apply {
                    moveTo(w * 0.36f, h * 0.52f)
                    lineTo(w * 0.47f, h * 0.63f)
                    lineTo(w * 0.66f, h * 0.40f)
                }
                drawPath(check, color = tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
