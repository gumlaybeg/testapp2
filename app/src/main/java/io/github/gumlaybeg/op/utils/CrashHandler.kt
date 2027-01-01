package io.github.gumlaybeg.op.utils

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import io.github.gumlaybeg.op.BuildConfig
import io.github.gumlaybeg.op.CrashActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

object CrashHandler {
    private const val TAG = "CrashHandler"
    private const val CRASH_DIR_NAME = "crash_logs"
    private const val MAX_CRASH_LOGS = 20
    const val CRASH_PROCESS_SUFFIX = ":crash"

    const val EXTRA_CRASH_REPORT = "extra_crash_report"
    const val EXTRA_CRASH_FILE_PATH = "extra_crash_file_path"
    const val EXTRA_SHOW_HISTORY = "extra_show_history"

    @Volatile
    private var installed = false

    fun isCrashProcess(context: Context): Boolean {
        val processName = getCurrentProcessName(context) ?: return false
        return processName.endsWith(CRASH_PROCESS_SUFFIX)
    }

    private fun getCurrentProcessName(context: Context): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Application.getProcessName()
        }
        val pid = Process.myPid()
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return manager?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName
    }

    fun install(application: Application) {
        if (installed || isCrashProcess(application)) return
        installed = true

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val report = buildCrashReport(application, thread, throwable)
                Log.e(TAG, report)
                val logFile = saveCrashLog(application, report)

                val intent = Intent(application, CrashActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                    putExtra(EXTRA_CRASH_REPORT, report.take(MAX_INTENT_REPORT_CHARS))
                    if (logFile != null) {
                        putExtra(EXTRA_CRASH_FILE_PATH, logFile.absolutePath)
                    }
                    putExtra(EXTRA_SHOW_HISTORY, false)
                }
                application.startActivity(intent)

                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (handlerError: Throwable) {
                Log.e(TAG, "Failed to handle uncaught exception", handlerError)
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun buildCrashReport(
        context: Context,
        thread: Thread,
        throwable: Throwable,
    ): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date())
        val stackTrace = Log.getStackTraceString(throwable).ifBlank {
            throwable.stackTraceToString()
        }
        val abis = Build.SUPPORTED_ABIS?.joinToString(", ").orEmpty()

        return buildString {
            appendLine("=== App Crash Report ===")
            appendLine("Time: $timestamp")
            appendLine("App: ${context.packageName}")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) | Debug: ${BuildConfig.DEBUG}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.BRAND}/${Build.PRODUCT})")
            appendLine("ABIs: $abis")
            appendLine("Thread: ${thread.name} (id=${thread.id})")
            appendLine("Exception: ${throwable::class.java.name}: ${throwable.message ?: "No message"}")
            appendLine()
            appendLine("=== Stack Trace ===")
            appendLine(stackTrace.trimEnd())
        }
    }

    fun getCrashDir(context: Context): File =
        File(context.filesDir, CRASH_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun saveCrashLog(context: Context, report: String): File? =
        runCatching {
            val dir = getCrashDir(context)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
            val file = File(dir, "crash_$stamp.txt")
            file.writeText(report, Charsets.UTF_8)
            pruneOldLogs(dir)
            file
        }.onFailure {
            Log.e(TAG, "Failed to write crash log file", it)
        }.getOrNull()

    fun getCrashLogs(context: Context): List<File> {
        val dir = File(context.filesDir, CRASH_DIR_NAME)
        if (!dir.exists()) return emptyList()
        return dir.listFiles { file -> file.isFile && file.extension == "txt" }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
    }

    fun clearCrashLogs(context: Context) {
        val dir = File(context.filesDir, CRASH_DIR_NAME)
        if (!dir.exists()) return
        dir.listFiles()?.forEach { it.delete() }
    }

    fun openCrashHistory(context: Context) {
        val intent = Intent(context, CrashActivity::class.java).apply {
            putExtra(EXTRA_SHOW_HISTORY, true)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }

    private fun pruneOldLogs(dir: File) {
        val files = dir.listFiles { file -> file.isFile && file.extension == "txt" }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        files.drop(MAX_CRASH_LOGS).forEach { it.delete() }
    }

    // Stay safely below Android's Binder transaction limit (~1 MB) when passing text in an Intent.
    private const val MAX_INTENT_REPORT_CHARS = 200_000
}
