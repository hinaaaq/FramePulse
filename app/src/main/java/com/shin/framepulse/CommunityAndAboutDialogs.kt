package com.shin.framepulse

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

private const val MIN_BENCHMARK_SECONDS = 15

@Immutable
data class LeaderboardEntry(
    val nickname: String,
    val device: String,
    val game: String,
    val avgFps: Int,
    val onePctLow: Int = 0,
    val tempC: Int,
    val score: Int,
    val source: String = "",
    val isOwner: Boolean
)

internal fun computeLeaderboardProofV2(
    clientKey: String,
    timestampMs: Long,
    email: String,
    device: String,
    game: String,
    avgFps: Int,
    onePctLow: Int,
    tempC: Int,
    durationSec: Int,
    source: String
): String {
    val cleanEmail = email.trim().lowercase(Locale.US)
    val cleanKey = clientKey.trim().lowercase(Locale.US)
    val raw = "fp-ac-v2:$cleanKey:$timestampMs:$cleanEmail:$device:$game:$avgFps:$onePctLow:$tempC:$durationSec:$source"
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

private fun detectDefaultGameName(): String {
    val pkg = Prefs.lastGamePackage.lowercase(Locale.US)
    return when {
        pkg.contains("valorant") || pkg.contains("codev") -> "Valorant Mobile"
        pkg.contains("mobile.legends") -> "MLBB"
        pkg.contains("pubg") || pkg.contains("tencent.ig") -> "PUBG Mobile"
        pkg.contains("freefire") -> "Free Fire"
        pkg.contains("sgame") -> "HOK"
        pkg.contains("genshin") -> "Genshin"
        else -> "Valorant Mobile"
    }
}

suspend fun fetchLeaderboardTop(): Result<List<LeaderboardEntry>> = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    runCatching {
        val url = URL("${SupportConfig.CLOUD_API_BASE.trimEnd('/')}/api/leaderboard/top")
        val c = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
        }
        conn = c
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (text.isBlank()) error("HTTP $code")
        val json = JSONObject(text)
        val arr = json.optJSONArray("entries")
        val out = mutableListOf<LeaderboardEntry>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    LeaderboardEntry(
                        nickname = o.optString("nickname", "Player"),
                        device = o.optString("device", "Android"),
                        game = o.optString("game", "Valorant Mobile"),
                        avgFps = o.optInt("avgFps", 60),
                        onePctLow = o.optInt("onePctLow", 0),
                        tempC = o.optInt("tempC", 38),
                        score = o.optInt("score", 600),
                        source = o.optString("source", ""),
                        isOwner = o.optBoolean("isOwner", false)
                    )
                )
            }
        }
        out
    }.also {
        runCatching { conn?.disconnect() }
    }
}

suspend fun submitLeaderboardScore(
    email: String,
    nickname: String,
    game: String,
    benchmark: BenchmarkSummary
): Result<Pair<Int, List<LeaderboardEntry>>> = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    runCatching {
        val url = URL("${SupportConfig.CLOUD_API_BASE.trimEnd('/')}/api/leaderboard/submit")
        val c = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12000
            readTimeout = 12000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        conn = c
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}"
            .replace(Regex("[^a-zA-Z0-9 _.-]"), "")
            .trim()
            .take(24)
            .ifBlank { "Android" }
        val cleanGame = game.replace(Regex("[^a-zA-Z0-9 _.-]"), "").trim().take(24).ifBlank { "Valorant Mobile" }
        val avgFps = benchmark.avgFps.roundToInt().coerceIn(10, 144)
        val onePctLow = benchmark.onePercentLowFps.coerceIn(1, avgFps)
        val tempC = benchmark.peakTempC.roundToInt().coerceIn(20, 65)
        val durationSec = benchmark.durationSec.coerceAtLeast(1)
        val source = if (benchmark.sourceLabel == "SF") "SF" else "STD"
        val clientKey = Prefs.getOrCreateLeaderboardClientKey()
        val timestampMs = System.currentTimeMillis()
        val proof = computeLeaderboardProofV2(
            clientKey = clientKey,
            timestampMs = timestampMs,
            email = email,
            device = deviceName,
            game = cleanGame,
            avgFps = avgFps,
            onePctLow = onePctLow,
            tempC = tempC,
            durationSec = durationSec,
            source = source
        )

        val payload = JSONObject()
            .put("email", email)
            .put("clientKey", clientKey)
            .put("timestampMs", timestampMs)
            .put("nickname", nickname)
            .put("device", deviceName)
            .put("game", cleanGame)
            .put("avgFps", avgFps)
            .put("onePctLow", onePctLow)
            .put("tempC", tempC)
            .put("durationSec", durationSec)
            .put("source", source)
            .put("proof", proof)
            .toString()

        c.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        val json = JSONObject(text.ifBlank { "{}" })
        if (code !in 200..299 || !json.optBoolean("ok", false)) {
            error(json.optString("error", "HTTP $code"))
        }

        val rank = json.optInt("rank", 0)
        val arr = json.optJSONArray("entries")
        val out = mutableListOf<LeaderboardEntry>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    LeaderboardEntry(
                        nickname = o.optString("nickname", "Player"),
                        device = o.optString("device", "Android"),
                        game = o.optString("game", "Valorant Mobile"),
                        avgFps = o.optInt("avgFps", 60),
                        onePctLow = o.optInt("onePctLow", 0),
                        tempC = o.optInt("tempC", 38),
                        score = o.optInt("score", 600),
                        source = o.optString("source", ""),
                        isOwner = o.optBoolean("isOwner", false)
                    )
                )
            }
        }
        rank to out
    }.also {
        runCatching { conn?.disconnect() }
    }
}

fun saveFlexCardToGallery(
    context: Context,
    nickname: String,
    game: String,
    avgFps: Int,
    onePctLow: Int,
    tempC: Int,
    durationSec: Int,
    sourceLabel: String,
    rank: Int,
    isOwner: Boolean
): Boolean {
    var bmp: Bitmap? = null
    return runCatching {
        val w = 1080
        val h = 620
        val created = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp = created
        val canvas = Canvas(created)

        val bgColors = if (isOwner) {
            intArrayOf(0xFF1A0B12.toInt(), 0xFF2B1218.toInt(), 0xFF1F1708.toInt())
        } else {
            intArrayOf(0xFF090D16.toInt(), 0xFF111C33.toInt(), 0xFF0B2528.toInt())
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgColors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 36f, 36f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isOwner) 8f else 6f
            color = if (isOwner) 0xFFFACC15.toInt() else 0xFF10B981.toInt()
        }
        canvas.drawRoundRect(RectF(12f, 12f, w - 12f, h - 12f), 32f, 32f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isOwner) 0xFFFACC15.toInt() else 0xFF34D399.toInt()
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            textSize = 28f
        }
        val bigStatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isOwner) 0xFFFDE047.toInt() else 0xFF38BDF8.toInt()
            textSize = 92f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerText = if (isOwner) "FRAMEPULSE // FOUNDER & DEV EDITION" else "FRAMEPULSE // VERIFIED BENCHMARK"
        canvas.drawText(headerText, 54f, 84f, accentPaint)
        val displayNick = if (isOwner) "${nickname.ifBlank { "Shin" }} [OWNER]" else nickname.ifBlank { "Player" }
        canvas.drawText(displayNick, 54f, 160f, titlePaint)
        canvas.drawText("Game: $game  •  Device: ${Build.MODEL}", 54f, 210f, subPaint)

        canvas.drawText("$avgFps FPS", 54f, 355f, bigStatPaint)
        canvas.drawText("1% Low: $onePctLow FPS  •  Peak: ${tempC}°C  •  ${durationSec}s ($sourceLabel)", 54f, 428f, subPaint)
        val rankText = when {
            isOwner && rank > 0 -> "OWNER PRIVILEGE • GLOBAL RANK #$rank"
            isOwner -> "VERIFIED DEVELOPER / OWNER"
            rank > 0 -> "GLOBAL RANK #$rank"
            else -> "VERIFIED RECORDING"
        }
        canvas.drawText(rankText, 54f, 500f, accentPaint)
        canvas.drawText("github.com/hinaaaq/FramePulse", 54f, 568f, subPaint)

        val filename = "FramePulse_Flex_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FramePulse")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            val written = context.contentResolver.openOutputStream(uri)?.use { out ->
                created.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: false
            if (!written) {
                runCatching { context.contentResolver.delete(uri, null, null) }
                return false
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val dir = File(baseDir, "FramePulse").apply { mkdirs() }
            val file = File(dir, filename)
            FileOutputStream(file).use { out ->
                created.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }.also {
        runCatching { bmp?.recycle() }
    }.getOrDefault(false)
}

@Composable
private fun LeaderboardInlineStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LeaderboardDialog(email: String, isOwner: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme = LocalAppTheme.current
    var entries by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var submitting by remember { mutableStateOf(false) }
    var savingCard by remember { mutableStateOf(false) }
    var myRank by remember { mutableIntStateOf(0) }
    var nickname by remember { mutableStateOf(if (isOwner) "Shin" else Build.MODEL.take(14)) }
    var selectedGame by remember { mutableStateOf(detectDefaultGameName()) }

    val validSessions = remember {
        TelemetryHub.loadHistory().filter {
            it.durationSec >= MIN_BENCHMARK_SECONDS && it.avgFps >= 10f && it.peakTempC >= 20f
        }
    }
    var selectedSessionIdx by remember { mutableIntStateOf(0) }
    val activeBenchmark = validSessions.getOrNull(selectedSessionIdx)

    val games = listOf("Valorant Mobile", "MLBB", "PUBG Mobile", "Free Fire", "HOK", "Genshin")

    LaunchedEffect(reloadTrigger) {
        loading = true
        loadError = null
        fetchLeaderboardTop()
            .onSuccess { entries = it }
            .onFailure { err ->
                loadError = err.message?.take(72)?.ifBlank { null }
                    ?: AppStrings.pick(
                        en = "Unable to reach the leaderboard server.",
                        id = "Tidak dapat terhubung ke server peringkat.",
                        ja = "ランキングサーバーに接続できません。",
                        es = "No se pudo conectar al servidor de clasificación.",
                        pt = "Não foi possível conectar ao servidor do ranking."
                    )
            }
        loading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = theme.cardBg),
            border = BorderStroke(1.dp, theme.borderSubtle)
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniVectorIcon("trophy", theme.accent, Modifier.size(18.dp))
                        Text(
                            AppStrings.pick(
                                en = "Leaderboard",
                                id = "Peringkat Global",
                                ja = "ランキング",
                                es = "Clasificación",
                                pt = "Ranking Global"
                            ),
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EmeraldNeon.copy(alpha = 0.14f))
                                .border(1.dp, EmeraldNeon.copy(alpha = 0.36f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("RECORDER", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp)
                        }
                        if (isOwner) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AmberVolt)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("DEV", color = contrastOn(AmberVolt), fontWeight = FontWeight.ExtraBold, fontSize = 9.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        AppStrings.pick(
                            en = "Scores are locked directly from Benchmark Recorder sessions with a per-install device key.",
                            id = "Skor dikunci langsung dari sesi Benchmark Recorder dengan kunci perangkat unik.",
                            ja = "スコアはベンチマーク記録から直接取得され、端末固有キーで保護されます。",
                            es = "Las puntuaciones se bloquean desde sesiones grabadas con una clave única por instalación.",
                            pt = "As pontuações são vinculadas às sessões gravadas com uma chave única por instalação."
                        ),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { if (it.length <= 18) nickname = it },
                        label = {
                            Text(
                                AppStrings.pick(en = "Nickname", id = "Nickname", ja = "ニックネーム", es = "Apodo", pt = "Apelido"),
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.borderSubtle,
                            focusedLabelColor = theme.accent,
                            unfocusedLabelColor = TextSecondary,
                            cursorColor = theme.accent,
                            focusedContainerColor = theme.bgDark.copy(alpha = 0.55f),
                            unfocusedContainerColor = theme.bgDark.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    if (activeBenchmark == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.surfaceElevated)
                                .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    AppStrings.pick(
                                        en = "No valid Benchmark recording yet",
                                        id = "Belum ada rekaman Benchmark valid",
                                        ja = "有効なベンチマーク記録がまだありません",
                                        es = "Aún no hay una grabación de Benchmark válida",
                                        pt = "Ainda não há gravação de Benchmark válida"
                                    ),
                                    color = AmberVolt,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    AppStrings.pick(
                                        en = "Record a game session of at least ${MIN_BENCHMARK_SECONDS}s using the Benchmark Recorder in the Monitor tab.",
                                        id = "Rekam sesi game minimal ${MIN_BENCHMARK_SECONDS} detik lewat Benchmark Recorder di tab Monitor.",
                                        ja = "モニタータブのベンチマーク記録で ${MIN_BENCHMARK_SECONDS} 秒以上のセッションを記録してください。",
                                        es = "Graba una sesión de al menos ${MIN_BENCHMARK_SECONDS}s con el Grabador en la pestaña Monitor.",
                                        pt = "Grave uma sessão de pelo menos ${MIN_BENCHMARK_SECONDS}s usando o Gravador na aba Monitor."
                                    ),
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.surfaceElevated)
                                .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Benchmark • ${activeBenchmark.timestamp}",
                                    color = EmeraldNeon,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                if (validSessions.size > 1) {
                                    TextButton(
                                        onClick = { selectedSessionIdx = (selectedSessionIdx + 1) % validSessions.size },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        val runLbl = AppStrings.pick(en = "Run", id = "Sesi", ja = "記録", es = "Sesión", pt = "Sessão")
                                        Text(
                                            "$runLbl ${selectedSessionIdx + 1}/${validSessions.size}",
                                            color = theme.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LeaderboardInlineStat(
                                    "AVG FPS",
                                    String.format(Locale.US, "%.1f", activeBenchmark.avgFps),
                                    theme.accent,
                                    Modifier.weight(1f)
                                )
                                LeaderboardInlineStat(
                                    "1% LOW",
                                    "${activeBenchmark.onePercentLowFps}",
                                    TextPrimary,
                                    Modifier.weight(1f)
                                )
                                LeaderboardInlineStat(
                                    "PEAK °C",
                                    String.format(Locale.US, "%.1f°", activeBenchmark.peakTempC),
                                    if (activeBenchmark.peakTempC >= 42f) CrimsonAccent else TextPrimary,
                                    Modifier.weight(1f)
                                )
                                LeaderboardInlineStat(
                                    "SOURCE",
                                    "${activeBenchmark.durationSec}s ${activeBenchmark.sourceLabel}",
                                    TextPrimary,
                                    Modifier.weight(1.1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val idx = (games.indexOf(selectedGame) + 1) % games.size
                                selectedGame = games[idx]
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, theme.borderSubtle)
                        ) {
                            Text(
                                "Game: $selectedGame",
                                color = theme.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            enabled = activeBenchmark != null && !submitting,
                            onClick = {
                                val bench = activeBenchmark ?: return@Button
                                if (email.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        AppStrings.pick(
                                            en = "Link a Google account in Settings first to submit scores",
                                            id = "Tautkan akun Google dulu di menu Setelan untuk kirim skor",
                                            ja = "スコアを送信するには設定から Google アカウントを連携してください",
                                            es = "Vincula una cuenta de Google en Ajustes antes de enviar puntuaciones",
                                            pt = "Vincule uma conta Google nas Configurações antes de enviar pontuações"
                                        ),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@Button
                                }
                                submitting = true
                                scope.launch {
                                    submitLeaderboardScore(email, nickname, selectedGame, bench)
                                        .onSuccess { (rank, list) ->
                                            myRank = rank
                                            entries = list
                                            loadError = null
                                            Toast.makeText(
                                                context,
                                                AppStrings.pick(
                                                    en = "Score submitted: Rank #$rank",
                                                    id = "Skor terkirim: Rank #$rank",
                                                    ja = "スコアを送信しました: #$rank 位",
                                                    es = "Puntuación enviada: Puesto #$rank",
                                                    pt = "Pontuação enviada: Posição #$rank"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        .onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                AppStrings.pick(
                                                    en = "Submission failed: ${err.message}",
                                                    id = "Gagal mengirim skor: ${err.message}",
                                                    ja = "送信に失敗しました: ${err.message}",
                                                    es = "Error al enviar: ${err.message}",
                                                    pt = "Falha ao enviar: ${err.message}"
                                                ),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    submitting = false
                                }
                            },
                            modifier = Modifier.heightIn(min = 44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon)
                        ) {
                            Text(
                                if (submitting) "..."
                                else AppStrings.pick(
                                    en = "Submit Score",
                                    id = "Kirim Skor",
                                    ja = "スコア送信",
                                    es = "Enviar",
                                    pt = "Enviar"
                                ),
                                color = contrastOn(EmeraldNeon),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    val cardBtnBg = if (isOwner) AmberVolt else theme.accent
                    Button(
                        enabled = activeBenchmark != null && !savingCard,
                        onClick = {
                            val bench = activeBenchmark ?: return@Button
                            savingCard = true
                            val nickSnap = nickname
                            val gameSnap = selectedGame
                            val rankSnap = myRank
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    saveFlexCardToGallery(
                                        context = context,
                                        nickname = nickSnap,
                                        game = gameSnap,
                                        avgFps = bench.avgFps.roundToInt(),
                                        onePctLow = bench.onePercentLowFps,
                                        tempC = bench.peakTempC.roundToInt(),
                                        durationSec = bench.durationSec,
                                        sourceLabel = bench.sourceLabel,
                                        rank = rankSnap,
                                        isOwner = isOwner
                                    )
                                }
                                savingCard = false
                                Toast.makeText(
                                    context,
                                    if (ok) {
                                        AppStrings.pick(
                                            en = "Flex Card saved to Gallery (Pictures/FramePulse)",
                                            id = "Flex Card disimpan ke Galeri (Pictures/FramePulse)",
                                            ja = "Flex カードをギャラリー (Pictures/FramePulse) に保存しました",
                                            es = "Tarjeta guardada en Galería (Pictures/FramePulse)",
                                            pt = "Cartão salvo na Galeria (Pictures/FramePulse)"
                                        )
                                    } else {
                                        AppStrings.pick(
                                            en = "Failed to save card",
                                            id = "Gagal menyimpan kartu",
                                            ja = "カードの保存に失敗しました",
                                            es = "Error al guardar la tarjeta",
                                            pt = "Falha ao salvar o cartão"
                                        )
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cardBtnBg)
                    ) {
                        Text(
                            if (isOwner) {
                                AppStrings.pick(
                                    en = "Save Flex Card (Founder Gold)",
                                    id = "Simpan Flex Card (Founder Gold)",
                                    ja = "Flex カードを保存 (Founder Gold)",
                                    es = "Guardar Flex Card (Founder Gold)",
                                    pt = "Salvar Flex Card (Founder Gold)"
                                )
                            } else {
                                AppStrings.pick(
                                    en = "Save Flex Card to Gallery (PNG)",
                                    id = "Simpan Flex Card ke Galeri (PNG)",
                                    ja = "Flex カードをギャラリーに保存 (PNG)",
                                    es = "Guardar Flex Card en Galería (PNG)",
                                    pt = "Salvar Flex Card na Galeria (PNG)"
                                )
                            },
                            color = contrastOn(cardBtnBg),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        AppStrings.pick(
                            en = "Global Top Rankings",
                            id = "Peringkat Global Teratas",
                            ja = "グローバル上位ランキング",
                            es = "Mejores Puntuaciones Globales",
                            pt = "Melhores Pontuações Globais"
                        ),
                        color = theme.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                when {
                    loading -> {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 84.dp)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = theme.accent,
                                    strokeWidth = 2.2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    AppStrings.pick(
                                        en = "Loading global rankings...",
                                        id = "Memuat peringkat global...",
                                        ja = "ランキングを読み込み中...",
                                        es = "Cargando clasificación global...",
                                        pt = "Carregando ranking global..."
                                    ),
                                    color = TextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                    loadError != null -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(theme.surfaceElevated)
                                    .border(1.dp, CrimsonAccent.copy(alpha = 0.42f), RoundedCornerShape(11.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    AppStrings.pick(
                                        en = "Failed to load rankings: $loadError",
                                        id = "Gagal memuat peringkat: $loadError",
                                        ja = "ランキングの取得に失敗しました: $loadError",
                                        es = "Error al cargar la clasificación: $loadError",
                                        pt = "Falha ao carregar o ranking: $loadError"
                                    ),
                                    color = TextPrimary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                                OutlinedButton(
                                    onClick = { reloadTrigger++ },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        AppStrings.pick(
                                            en = "Retry",
                                            id = "Coba Lagi",
                                            ja = "再試行",
                                            es = "Reintentar",
                                            pt = "Tentar Novamente"
                                        ),
                                        color = theme.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                    entries.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(theme.surfaceElevated)
                                    .border(1.dp, theme.borderSubtle, RoundedCornerShape(11.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    AppStrings.pick(
                                        en = "No scores recorded yet. Record a 15s+ session in Monitor and tap Submit Score.",
                                        id = "Belum ada skor tercatat. Rekam sesi 15+ detik di tab Monitor lalu ketuk Kirim Skor.",
                                        ja = "スコアがまだありません。15秒以上記録して送信してください。",
                                        es = "Aún no hay puntuaciones. Graba una sesión de 15s+ y pulsa Enviar.",
                                        pt = "Nenhuma pontuação ainda. Grave uma sessão de 15s+ e toque em Enviar."
                                    ),
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                    else -> {
                        itemsIndexed(
                            items = entries,
                            key = { idx, item -> "${item.nickname}_${item.game}_$idx" }
                        ) { idx, item ->
                            val rankColor = when (idx) {
                                0 -> AmberVolt
                                1 -> Color(0xFFE2E8F0)
                                2 -> Color(0xFFFDBA74)
                                else -> TextSecondary
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (item.isOwner) Color(0xFF2B161B) else theme.surfaceElevated)
                                    .border(
                                        width = 1.dp,
                                        color = when {
                                            item.isOwner -> AmberVolt.copy(alpha = 0.7f)
                                            idx == 0 -> AmberVolt.copy(alpha = 0.4f)
                                            else -> theme.borderSubtle
                                        },
                                        shape = RoundedCornerShape(11.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(30.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (idx < 3) rankColor.copy(alpha = 0.14f) else Color.Transparent)
                                        .padding(vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "#${idx + 1}",
                                        color = rankColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            item.nickname,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.isOwner) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(AmberVolt)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("OWNER", color = contrastOn(AmberVolt), fontWeight = FontWeight.ExtraBold, fontSize = 9.sp)
                                            }
                                        }
                                    }
                                    val srcTag = if (item.source.isNotBlank()) " • ${item.source}" else ""
                                    Text(
                                        "${item.game} • ${item.device}$srcTag",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    val lowTxt = if (item.onePctLow > 0) " (${item.onePctLow})" else ""
                                    Text(
                                        "${item.avgFps} FPS$lowTxt",
                                        color = EmeraldNeon,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        "${item.tempC}°C • ${item.score} pts",
                                        color = TextSecondary,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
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
}

@Composable
fun AboutAppDialog(isOwner: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val theme = LocalAppTheme.current
    val appVer = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.4.1"
        }.getOrDefault("1.4.1")
    }
    val browserErr = AppStrings.pick(
        en = "Failed to open browser",
        id = "Gagal membuka browser",
        ja = "ブラウザを開けませんでした",
        es = "No se pudo abrir el navegador",
        pt = "Falha ao abrir o navegador"
    )
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = theme.cardBg)
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            if (isOwner) listOf(Color(0xFF1F0E14), theme.cardBg)
                            else listOf(theme.accent.copy(alpha = 0.08f), theme.cardBg)
                        )
                    )
                    .border(1.dp, if (isOwner) AmberVolt.copy(alpha = 0.65f) else theme.borderSubtle, RoundedCornerShape(20.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FramePulseLogoMark(
                    accent = if (isOwner) AmberVolt else theme.accent,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text("FramePulse v$appVer", color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                if (isOwner) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberVolt)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text("VERIFIED OWNER / DEV", color = contrastOn(AmberVolt), fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                    }
                } else {
                    Text(
                        AppStrings.pick(
                            en = "Free Shizuku Telemetry & Thermal Engine",
                            id = "Monitor Telemetri & Suhu Shizuku Gratis",
                            ja = "無料 Shizuku テレメトリ & 温度モニター",
                            es = "Motor Gratuito de Telemetría y Temperatura Shizuku",
                            pt = "Motor Gratuito de Telemetria e Temperatura Shizuku"
                        ),
                        color = theme.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.surfaceElevated)
                        .border(1.dp, theme.borderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Developer: Shin (hinaaaq)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})", color = TextSecondary, fontSize = 11.sp)
                    Text("Engine: SurfaceFlinger • Shizuku UID 2000 • Free", color = TextSecondary, fontSize = 11.sp)
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SupportConfig.TAKO_SUPPORT_URL))
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, browserErr, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberVolt)
                ) {
                    Text(
                        AppStrings.pick(
                            en = "Support Developer on Tako",
                            id = "Dukung Developer via Tako",
                            ja = "Tako で開発者を応援",
                            es = "Apoyar al Desarrollador en Tako",
                            pt = "Apoiar o Desenvolvedor no Tako"
                        ),
                        color = contrastOn(AmberVolt),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/hinaaaq/FramePulse"))
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, browserErr, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, theme.borderSubtle)
                ) {
                    Text(
                        AppStrings.pick(
                            en = "Open GitHub Repository (hinaaaq/FramePulse)",
                            id = "Buka Repository GitHub (hinaaaq/FramePulse)",
                            ja = "GitHub リポジトリを開く (hinaaaq/FramePulse)",
                            es = "Abrir Repositorio GitHub (hinaaaq/FramePulse)",
                            pt = "Abrir Repositório GitHub (hinaaaq/FramePulse)"
                        ),
                        color = theme.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text(
                        AppStrings.pick(en = "Close", id = "Tutup", ja = "閉じる", es = "Cerrar", pt = "Fechar"),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
