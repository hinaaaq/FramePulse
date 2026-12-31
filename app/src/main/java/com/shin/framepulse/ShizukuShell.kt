package com.shin.framepulse

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.Method
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Unified, injection-safe, deadlock-free Shizuku shell runner.
 */
object ShizukuShell {

    private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    private val newProcessMethod: Method? by lazy {
        runCatching {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
        }.getOrNull()
    }

    private val watchdog = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "FramePulse-ShizukuWatchdog").apply { isDaemon = true }
    }

    fun sanitizePackage(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        if (clean.length > 128) return ""
        return if (PACKAGE_REGEX.matches(clean)) clean else ""
    }

    fun isBinderAlive(): Boolean =
        runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun isReady(): Boolean =
        runCatching {
            Shizuku.pingBinder() &&
                !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

    /**
     * Opens Shizuku (if service is stopped) or requests runtime Shizuku permission (if binder is alive
     * but permission is not granted yet). Returns a localized user-facing toast message.
     */
    fun ensureReadyOrPrompt(context: Context, requestCode: Int = 100): String? {
        if (isReady()) return null
        if (!isBinderAlive()) {
            return openShizukuApp(context, notRunning = true)
        }
        val preV11 = runCatching { Shizuku.isPreV11() }.getOrDefault(false)
        if (preV11) {
            return AppStrings.pick(
                en = "Please update Shizuku to the latest version",
                id = "Perbarui aplikasi Shizuku ke versi terbaru",
                ja = "Shizukuを最新バージョンに更新してください",
                es = "Actualiza Shizuku a la última versión",
                pt = "Atualize o Shizuku para a versão mais recente"
            )
        }
        runCatching { Shizuku.requestPermission(requestCode) }
        return AppStrings.pick(
            en = "Shizuku permission needed: tap Allow on the prompt then try again",
            id = "Izin Shizuku diperlukan: ketuk Izinkan pada popup lalu coba lagi",
            ja = "Shizuku権限が必要です: ポップアップで「許可」をタップしてから再試行してください",
            es = "Se requiere permiso de Shizuku: toca Permitir y vuelve a intentarlo",
            pt = "Permissão do Shizuku necessária: toque em Permitir e tente novamente"
        )
    }

    fun openShizukuApp(context: Context, notRunning: Boolean = !isBinderAlive()): String {
        val launchIntent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }
            if (notRunning) {
                AppStrings.pick(
                    en = "Shizuku not active: opening Shizuku app...",
                    id = "Shizuku belum aktif: membuka aplikasi Shizuku...",
                    ja = "Shizukuが無効です: Shizukuアプリを開いています...",
                    es = "Shizuku inactivo: abriendo la app Shizuku...",
                    pt = "Shizuku inativo: abrindo o app Shizuku..."
                )
            } else {
                AppStrings.pick(
                    en = "Opening Shizuku app...",
                    id = "Membuka aplikasi Shizuku...",
                    ja = "Shizukuアプリを開いています...",
                    es = "Abriendo la app Shizuku...",
                    pt = "Abrindo o app Shizuku..."
                )
            }
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
            AppStrings.pick(
                en = "Shizuku not installed: opening official page...",
                id = "Shizuku belum terpasang: membuka halaman resmi...",
                ja = "Shizuku未インストール: 公式サイトを開いています...",
                es = "Shizuku no instalado: abriendo página oficial...",
                pt = "Shizuku não instalado: abrindo página oficial..."
            )
        }
    }

    fun openPersistentShell(): Process? {
        if (!isReady()) return null
        val method = newProcessMethod ?: return null
        return runCatching {
            method.invoke(
                null,
                arrayOf("sh", "-c", "exec 2>/dev/null; exec sh"),
                null,
                null
            ) as? Process
        }.getOrNull()
    }

    fun exec(command: String, timeoutMs: Long = 20_000L): Pair<Boolean, String> {
        if (!isReady()) {
            return false to AppStrings.pick(
                en = "Shizuku is not active or permission not granted",
                id = "Shizuku belum aktif atau izin belum diberikan",
                ja = "Shizukuが無効か、権限が許可されていません",
                es = "Shizuku no está activo o sin permiso",
                pt = "O Shizuku não está ativo ou sem permissão"
            )
        }
        val method = newProcessMethod ?: return false to AppStrings.pick(
            en = "Shizuku shell API unavailable on this Shizuku version",
            id = "API shell Shizuku tidak tersedia di versi Shizuku ini",
            ja = "このバージョンのShizukuではシェルAPIを利用できません",
            es = "La API shell de Shizuku no está disponible en esta versión",
            pt = "A API shell do Shizuku não está disponível nesta versão"
        )
        val procRef = AtomicReference<Process?>(null)
        val timedOut = AtomicBoolean(false)
        val timer = watchdog.schedule({
            timedOut.set(true)
            runCatching { procRef.get()?.destroyForcibly() }
        }, timeoutMs.coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)

        return try {
            val p = (method.invoke(
                null,
                arrayOf("sh", "-c", "{ $command ; } 2>&1"),
                null,
                null
            ) as? Process) ?: return false to AppStrings.pick(
                en = "Failed to start Shizuku shell process",
                id = "Gagal memulai proses shell Shizuku",
                ja = "Shizukuシェルプロセスの起動に失敗しました",
                es = "Error al iniciar el proceso shell de Shizuku",
                pt = "Falha ao iniciar o processo shell do Shizuku"
            )
            procRef.set(p)
            if (timedOut.get()) {
                runCatching { p.destroyForcibly() }
            }
            runCatching { p.outputStream.close() }

            val sb = StringBuilder()
            BufferedReader(InputStreamReader(p.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    if (sb.length < 4096) {
                        if (sb.isNotEmpty()) sb.append('\n')
                        sb.append(line)
                    }
                }
            }
            val code = p.waitFor()
            if (timedOut.get()) {
                false to AppStrings.pick(
                    en = "Shizuku command timed out",
                    id = "Perintah Shizuku melewati batas waktu",
                    ja = "Shizukuコマンドがタイムアウトしました",
                    es = "El comando de Shizuku agotó el tiempo de espera",
                    pt = "O comando do Shizuku atingiu o tempo limite"
                )
            } else {
                (code == 0) to sb.toString().trim()
            }
        } catch (t: Throwable) {
            val causeMsg = (t.cause?.message ?: t.message).orEmpty().trim()
            false to causeMsg.ifBlank {
                AppStrings.pick(
                    en = "Failed to run Shizuku command",
                    id = "Gagal menjalankan perintah Shizuku",
                    ja = "Shizukuコマンドの実行に失敗しました",
                    es = "Error al ejecutar comando de Shizuku",
                    pt = "Falha ao executar comando do Shizuku"
                )
            }
        } finally {
            timer.cancel(false)
            runCatching { procRef.get()?.destroyForcibly() }
        }
    }
}
