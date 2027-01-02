package io.github.mistyrinka.miria.data

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashLogEntry(
    val fileName: String,
    val timestampMs: Long,
    val summary: String,
    val content: String
)

/**
 * Local-only uncaught exception recorder.
 * Writes crash traces into app-private filesDir/crash_logs so the user can inspect
 * or manually share diagnostics from Settings -> About & Diagnostics.
 * Never auto-uploads telemetry (consistent with Miria's privacy policy).
 */
object MiriaCrashHandler {
    private const val DIR_NAME = "crash_logs"
    private const val MAX_LOGS = 10
    @Volatile
    private var installed = false

    fun install(context: Context, appVersionName: String, appVersionCode: Int) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    writeCrashLog(
                        dir = crashDir(appCtx),
                        threadName = thread.name,
                        throwable = throwable,
                        appVersionName = appVersionName,
                        appVersionCode = appVersionCode,
                        sdkInt = Build.VERSION.SDK_INT,
                        deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}"
                    )
                }
                previous?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun crashDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun writeCrashLog(
        dir: File,
        threadName: String,
        throwable: Throwable,
        appVersionName: String,
        appVersionCode: Int,
        sdkInt: Int,
        deviceLabel: String,
        nowMs: Long = System.currentTimeMillis()
    ): File {
        dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(nowMs))
        val file = File(dir, "crash_$stamp.txt")
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val body = buildString {
            appendLine("Miria Local Crash Report")
            appendLine("Timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date(nowMs))}")
            appendLine("App Version: $appVersionName ($appVersionCode)")
            appendLine("Android API: $sdkInt")
            appendLine("Device: $deviceLabel")
            appendLine("Thread: $threadName")
            appendLine("Exception: ${throwable::class.java.name}: ${throwable.message.orEmpty()}")
            appendLine("---")
            append(sw.toString())
        }
        file.writeText(body, Charsets.UTF_8)
        pruneOldLogs(dir)
        return file
    }

    fun listLogs(dir: File): List<CrashLogEntry> {
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".txt") }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .mapNotNull { file ->
                runCatching {
                    val text = file.readText(Charsets.UTF_8)
                    val summary = text.lineSequence()
                        .firstOrNull { it.startsWith("Exception:") }
                        ?.removePrefix("Exception:")
                        ?.trim()
                        .orEmpty()
                        .ifBlank { file.name }
                    CrashLogEntry(
                        fileName = file.name,
                        timestampMs = file.lastModified(),
                        summary = summary,
                        content = text
                    )
                }.getOrNull()
            }
    }

    fun clearLogs(dir: File) {
        dir.listFiles { f -> f.isFile && f.name.endsWith(".txt") }?.forEach { it.delete() }
    }

    private fun pruneOldLogs(dir: File) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".txt") }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
        if (files.size > MAX_LOGS) {
            files.drop(MAX_LOGS).forEach { it.delete() }
        }
    }
}
