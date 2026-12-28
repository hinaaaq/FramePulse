package com.shin.framepulse

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object AppIconManager {
    private const val ICON_FILENAME = "custom_app_icon.png"
    private const val TARGET_ICON_PX = 512

    /** Increments whenever the user sets or resets their custom photo icon so UI recomposes live. */
    var iconRevision by mutableIntStateOf(0)
        private set

    @Volatile
    private var cachedBitmap: Bitmap? = null

    private fun iconFile(context: Context): File = File(context.applicationContext.filesDir, ICON_FILENAME)

    fun loadCustomBitmap(context: Context): Bitmap? {
        cachedBitmap?.let { if (!it.isRecycled) return it }
        val file = iconFile(context)
        if (!file.exists()) return null
        val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        cachedBitmap = bmp
        return bmp
    }

    /** Decode a gallery photo safely (OOM-proof + EXIF orientation corrected) for interactive cropping. */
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

            // Respect EXIF orientation so portrait photos from Samsung/Android gallery aren't rotated
            val rotationDeg = runCatching {
                appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                    when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            if (rotationDeg == 0f) {
                raw
            } else {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (rotated !== raw) raw.recycle()
                rotated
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
            iconRevision++
            outBmp
        }.getOrNull()
    }

    fun clearCustomPhoto(context: Context) {
        runCatching { iconFile(context).delete() }
        cachedBitmap = null
        iconRevision++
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
        val shortcut = ShortcutInfoCompat.Builder(appCtx, "fp_custom_${System.currentTimeMillis()}")
            .setShortLabel(safeLabel)
            .setLongLabel(safeLabel)
            .setIcon(IconCompat.createWithAdaptiveBitmap(bitmap))
            .setIntent(launchIntent)
            .build()
        return runCatching {
            ShortcutManagerCompat.requestPinShortcut(appCtx, shortcut, null)
        }.getOrDefault(false)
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
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.borderSubtle)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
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
                Spacer(Modifier.height(14.dp))

                // Interactive Square Crop Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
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

                    // Rule-of-thirds guide grid + outer icon frame
                    ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = Color.White.copy(alpha = 0.25f)
                        val thirdW = size.width / 3f
                        val thirdH = size.height / 3f
                        drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1.dp.toPx())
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

    var customBmp by remember(rev) { mutableStateOf(AppIconManager.loadCustomBitmap(context)) }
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
                pendingCropBitmap = decoded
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
            },
            onConfirm = { boxPx, scale, ox, oy ->
                isProcessing = true
                pendingCropBitmap = null
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        AppIconManager.saveCroppedBitmap(context, srcBmp, boxPx, scale, ox, oy)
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
