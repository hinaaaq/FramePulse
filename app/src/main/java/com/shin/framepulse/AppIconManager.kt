package com.shin.framepulse

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object AppIconManager {
    private const val ICON_FILENAME = "custom_app_icon.png"
    private const val TARGET_ICON_PX = 512
    // Android Adaptive Icon full layer = 108dp while safe visible viewport = 72dp (512 * 108 / 72 = 768).
    private const val ADAPTIVE_CANVAS_PX = 768
    private const val ADAPTIVE_INSET_PX = (ADAPTIVE_CANVAS_PX - TARGET_ICON_PX) / 2

    /** Increments whenever the user sets or resets their custom photo icon so UI recomposes live. */
    var iconRevision by mutableIntStateOf(0)
        private set

    @Volatile
    private var cachedBitmap: Bitmap? = null

    @Volatile
    var isCacheLoaded: Boolean = false
        private set

    private fun iconFile(context: Context): File = File(context.applicationContext.filesDir, ICON_FILENAME)

    /** Non-blocking memory cache read safe to call during Compose composition (#09). */
    fun peekCachedBitmap(): Bitmap? = cachedBitmap?.takeIf { !it.isRecycled }

    /** Asynchronous disk loader so PNG decoding never runs on the main UI thread (#09). */
    suspend fun loadCustomBitmapAsync(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        cachedBitmap?.let { if (!it.isRecycled) return@withContext it }
        if (isCacheLoaded && cachedBitmap == null) return@withContext null
        val file = iconFile(context)
        val bmp = if (file.exists()) {
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        } else {
            null
        }
        cachedBitmap = bmp
        isCacheLoaded = true
        bmp
    }

    /** Decode a gallery photo safely (OOM-proof + full 8-state EXIF orientation/mirror corrected). */
    fun decodeSourcePhotoForCrop(context: Context, uri: Uri): Bitmap? {
        val appCtx = context.applicationContext
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appCtx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val maxDim = 1600
            while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = appCtx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val orientation = runCatching {
                appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val matrix = Matrix()
            var transformed = false
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                    matrix.setScale(-1f, 1f)
                    transformed = true
                }
                ExifInterface.ORIENTATION_ROTATE_180 -> {
                    matrix.setRotate(180f)
                    transformed = true
                }
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                    matrix.setRotate(180f)
                    matrix.postScale(-1f, 1f)
                    transformed = true
                }
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.setRotate(90f)
                    matrix.postScale(-1f, 1f)
                    transformed = true
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> {
                    matrix.setRotate(90f)
                    transformed = true
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.setRotate(-90f)
                    matrix.postScale(-1f, 1f)
                    transformed = true
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> {
                    matrix.setRotate(-90f)
                    transformed = true
                }
            }

            if (!transformed) {
                raw
            } else {
                val fixed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (fixed !== raw) raw.recycle()
                fixed
            }
        }.getOrNull()
    }

    /** Render exact user-cropped region into a crisp 512x512 PNG and persist it. */
    fun saveCroppedBitmap(
        context: Context,
        source: Bitmap,
        boxSizePx: Float,
        scale: Float,
        offsetX: Float,
        offsetY: Float
    ): Bitmap? {
        val appCtx = context.applicationContext
        return runCatching {
            val safeBox = boxSizePx.coerceAtLeast(1f)
            val bw = source.width.toFloat()
            val bh = source.height.toFloat()
            val baseScale = max(safeBox / bw, safeBox / bh)
            val ratio = TARGET_ICON_PX.toFloat() / safeBox

            val outBmp = Bitmap.createBitmap(TARGET_ICON_PX, TARGET_ICON_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBmp)
            val matrix = Matrix().apply {
                postTranslate(-bw / 2f, -bh / 2f)
                postScale(baseScale * scale * ratio, baseScale * scale * ratio)
                postTranslate(TARGET_ICON_PX / 2f + offsetX * ratio, TARGET_ICON_PX / 2f + offsetY * ratio)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, matrix, paint)

            val outFile = iconFile(appCtx)
            FileOutputStream(outFile).use { fos ->
                outBmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            cachedBitmap = outBmp
            isCacheLoaded = true
            iconRevision++
            outBmp
        }.getOrNull()
    }

    fun clearCustomPhoto(context: Context) {
        runCatching { iconFile(context).delete() }
        cachedBitmap = null
        isCacheLoaded = true
        iconRevision++
    }

    /**
     * Wraps the user's 512x512 crop inside Android's 72/108 safe zone on a 768x768 adaptive canvas
     * with a soft darkened edge bleed so launchers never cut off 33% of the photo (#08).
     */
    private fun buildSafeZoneAdaptiveBitmap(cropped512: Bitmap): Bitmap {
        val adaptive = Bitmap.createBitmap(ADAPTIVE_CANVAS_PX, ADAPTIVE_CANVAS_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(adaptive)
        val bleedPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(0x99000000.toInt(), PorterDuff.Mode.SRC_ATOP)
        }
        canvas.drawBitmap(
            cropped512,
            null,
            Rect(0, 0, ADAPTIVE_CANVAS_PX, ADAPTIVE_CANVAS_PX),
            bleedPaint
        )
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            cropped512,
            null,
            Rect(
                ADAPTIVE_INSET_PX,
                ADAPTIVE_INSET_PX,
                ADAPTIVE_INSET_PX + TARGET_ICON_PX,
                ADAPTIVE_INSET_PX + TARGET_ICON_PX
            ),
            fgPaint
        )
        return adaptive
    }

    fun pinCustomShortcutToHome(context: Context, label: String, bitmap: Bitmap): Boolean {
        val appCtx = context.applicationContext
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appCtx)) return false
        val safeLabel = label.trim().ifBlank { "FramePulse" }
        val launchIntent = Intent(appCtx, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        var adaptiveBmp: Bitmap? = null
        return try {
            val wrapped = buildSafeZoneAdaptiveBitmap(bitmap)
            adaptiveBmp = wrapped
            val shortcut = ShortcutInfoCompat.Builder(appCtx, "fp_custom_${System.currentTimeMillis()}")
                .setShortLabel(safeLabel)
                .setLongLabel(safeLabel)
                .setIcon(IconCompat.createWithAdaptiveBitmap(wrapped))
                .setIntent(launchIntent)
                .build()
            ShortcutManagerCompat.requestPinShortcut(appCtx, shortcut, null)
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { adaptiveBmp?.recycle() }
        }
    }
}

@Composable
private fun IconPhotoCropDialog(
    sourceBitmap: Bitmap,
    str: AppLocaleStrings,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (boxSizePx: Float, scale: Float, offsetX: Float, offsetY: Float) -> Unit
) {
    val theme = LocalAppTheme.current
    val config = LocalConfiguration.current
    // Bound crop preview height so controls remain visible and scrollable in Landscape (#10).
    val maxCropSide = ((config.screenHeightDp * 0.48f).dp).coerceIn(170.dp, 310.dp)
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    fun clampOffsets(newScale: Float, rawX: Float, rawY: Float): Pair<Float, Float> {
        val box = boxSize.width.toFloat().coerceAtLeast(1f)
        val bw = sourceBitmap.width.toFloat()
        val bh = sourceBitmap.height.toFloat()
        val baseScale = max(box / bw, box / bh)
        val dispW = bw * baseScale * newScale
        val dispH = bh * baseScale * newScale
        val maxX = ((dispW - box) / 2f).coerceAtLeast(0f)
        val maxY = ((dispH - box) / 2f).coerceAtLeast(0f)
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.borderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = str.cropPhotoTitle,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = str.cropPhotoHint,
                        color = TextSecondary,
                        fontSize = 11.5.sp
                    )
                }
                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .size(maxCropSide)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black)
                        .onSizeChanged { boxSize = it }
                        .pointerInput(sourceBitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                val (cx, cy) = clampOffsets(nextScale, offsetX + pan.x, offsetY + pan.y)
                                scale = nextScale
                                offsetX = cx
                                offsetY = cy
                            }
                        }
                ) {
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = "Crop Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )

                    // Rule-of-thirds grid + circular launcher safe-zone guide (#08).
                    ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = Color.White.copy(alpha = 0.22f)
                        val thirdW = size.width / 3f
                        val thirdH = size.height / 3f
                        drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1.dp.toPx())
                        drawCircle(
                            color = Color.White.copy(alpha = 0.40f),
                            radius = size.minDimension * 0.48f,
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${String.format(java.util.Locale.US, "%.1f", scale)}x",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(34.dp)
                    )
                    Slider(
                        value = scale,
                        onValueChange = { next ->
                            val clamped = next.coerceIn(1f, 4f)
                            val (cx, cy) = clampOffsets(clamped, offsetX, offsetY)
                            scale = clamped
                            offsetX = cx
                            offsetY = cy
                        },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = theme.borderSubtle
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, theme.borderSubtle)
                    ) {
                        Text(str.cropCancelBtn, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            onConfirm(boxSize.width.toFloat().coerceAtLeast(1f), scale, offsetX, offsetY)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text(str.applyCropBtn, color = contrastOn(accent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AppIconPickerCard(
    str: AppLocaleStrings,
    accent: Color
) {
    val context = LocalContext.current
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()
    val rev = AppIconManager.iconRevision

    var customBmp by remember(rev) { mutableStateOf(AppIconManager.peekCachedBitmap()) }
    LaunchedEffect(rev) {
        if (!AppIconManager.isCacheLoaded || customBmp == null) {
            customBmp = AppIconManager.loadCustomBitmapAsync(context)
        }
    }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var shortcutLabel by remember { mutableStateOf("FramePulse") }
    var isProcessing by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessing = true
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                AppIconManager.decodeSourcePhotoForCrop(context, uri)
            }
            isProcessing = false
            if (decoded != null) {
                val previous = pendingCropBitmap
                pendingCropBitmap = decoded
                if (previous != null && previous !== decoded) {
                    scope.launch {
                        kotlinx.coroutines.delay(150L)
                        runCatching { if (!previous.isRecycled) previous.recycle() }
                    }
                }
            } else {
                Toast.makeText(context, str.customIconErrorToast, Toast.LENGTH_SHORT).show()
            }
        }
    }

    pendingCropBitmap?.let { srcBmp ->
        IconPhotoCropDialog(
            sourceBitmap = srcBmp,
            str = str,
            accent = accent,
            onDismiss = {
                pendingCropBitmap = null
                scope.launch {
                    kotlinx.coroutines.delay(150L)
                    runCatching { if (!srcBmp.isRecycled) srcBmp.recycle() }
                }
            },
            onConfirm = { boxPx, scale, ox, oy ->
                isProcessing = true
                pendingCropBitmap = null
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        try {
                            AppIconManager.saveCroppedBitmap(context, srcBmp, boxPx, scale, ox, oy)
                        } finally {
                            runCatching { if (!srcBmp.isRecycled) srcBmp.recycle() }
                        }
                    }
                    isProcessing = false
                    if (saved != null) {
                        customBmp = saved
                        Toast.makeText(context, str.appIconApplied, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, str.customIconErrorToast, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    CyberCard {
        SectionTitle(
            title = str.appIconCardTitle,
            badge = if (customBmp != null) str.statusActive else str.modeStandard,
            accent = accent,
            iconType = "palette"
        )
        Text(
            text = str.appIconCardDesc,
            color = TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.surfaceElevated)
                    .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = customBmp
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Custom App Icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    FramePulseLogoMark(accent = accent, modifier = Modifier.size(44.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = shortcutLabel,
                    onValueChange = { if (it.length <= 20) shortcutLabel = it },
                    singleLine = true,
                    label = { Text(str.customIconNameLabel, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = theme.borderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = accent,
                        unfocusedLabelColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                enabled = !isProcessing,
                onClick = { galleryPicker.launch("image/*") },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text(
                    text = str.pickPhotoBtn,
                    color = contrastOn(accent),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                )
            }
            if (customBmp != null) {
                OutlinedButton(
                    onClick = {
                        AppIconManager.clearCustomPhoto(context)
                        customBmp = null
                    },
                    modifier = Modifier.heightIn(min = 44.dp),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, theme.borderSubtle)
                ) {
                    Text(
                        text = str.resetIconBtn,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        if (customBmp != null) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val bmp = customBmp ?: return@OutlinedButton
                    val ok = AppIconManager.pinCustomShortcutToHome(context, shortcutLabel, bmp)
                    Toast.makeText(
                        context,
                        if (ok) str.customIconPinnedToast else str.customIconErrorToast,
                        Toast.LENGTH_LONG
                    ).show()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Text(
                    text = str.pinIconBtn,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = str.customIconNote,
            color = TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 14.5.sp
        )
    }
}
