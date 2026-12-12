package com.shin.framepulse

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object AppIconManager {
    private const val ICON_FILENAME = "custom_app_icon.png"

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

    fun saveCustomPhotoFromUri(context: Context, uri: Uri): Bitmap? {
        val appCtx = context.applicationContext
        return runCatching {
            // 1. Read bounds first to avoid OutOfMemoryError on high-MP phone photos
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appCtx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val targetPx = 512
            while ((bounds.outWidth / sampleSize) > targetPx * 2 && (bounds.outHeight / sampleSize) > targetPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = appCtx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            // 2. Center-crop to square and scale cleanly to 512x512
            val side = minOf(raw.width, raw.height)
            val startX = (raw.width - side) / 2
            val startY = (raw.height - side) / 2
            val cropped = Bitmap.createBitmap(raw, startX, startY, side, side)
            val finalBmp = if (side != targetPx) {
                Bitmap.createScaledBitmap(cropped, targetPx, targetPx, true)
            } else {
                cropped
            }
            if (cropped !== raw && cropped !== finalBmp) cropped.recycle()
            if (raw !== finalBmp) raw.recycle()

            // 3. Persist cleanly in app-private storage
            val outFile = iconFile(appCtx)
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            cachedBitmap = finalBmp
            iconRevision++
            finalBmp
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
fun AppIconPickerCard(
    str: AppLocaleStrings,
    accent: Color
) {
    val context = LocalContext.current
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()
    val rev = AppIconManager.iconRevision

    var customBmp by remember(rev) { mutableStateOf(AppIconManager.loadCustomBitmap(context)) }
    var shortcutLabel by remember { mutableStateOf("FramePulse") }
    var isProcessing by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessing = true
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                AppIconManager.saveCustomPhotoFromUri(context, uri)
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
                modifier = Modifier.weight(1f),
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
                modifier = Modifier.fillMaxWidth(),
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
