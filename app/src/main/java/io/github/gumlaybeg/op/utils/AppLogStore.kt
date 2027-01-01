package io.github.gumlaybeg.op.utils

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

enum class AppLogLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR,
}

enum class AppLogCategory {
    PLAYBACK,
    NETWORK,
    ERROR,
    DEBUG,
    CRASH,
}

data class AppLogEntry(
    val id: Long,
    val timestamp: Long,
    val level: AppLogLevel,
    val category: AppLogCategory,
    val tag: String,
    val message: String,
    val stackTrace: String? = null,
) {
    fun formatForExport(): String {
        val dateStr = AppLogStore.formatTimestamp(timestamp)
        val base = "[$dateStr] [${level.name}] [${category.name}] [$tag] $message"
        return if (!stackTrace.isNullOrBlank()) "$base\n$stackTrace" else base
    }
}

object AppLogStore {
    private const val MAX_ENTRIES = 500
    private const val LOG_FILE_NAME = "app_debug_logs.log"
    private const val ENTRY_SEPARATOR = "\n---LOG_ENTRY---\n"
    private const val FIELD_SEPARATOR = "\t|\t"

    private val idCounter = AtomicLong(1L)
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val lock = Any()
    private var logFile: File? = null

    private val _entries = MutableStateFlow<List<AppLogEntry>>(emptyList())
    val entries: StateFlow<List<AppLogEntry>> = _entries.asStateFlow()

    fun init(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            if (logFile == null) {
                logFile = File(appContext.filesDir, LOG_FILE_NAME)
                loadPersistedLogs()
            }
        }
    }

    private fun loadPersistedLogs() {
        val file = logFile ?: return
        if (!file.exists()) return
        runCatching {
            val raw = file.readText()
            if (raw.isBlank()) return
            val parsed = raw.split(ENTRY_SEPARATOR)
                .mapNotNull { block ->
                    val trimmed = block.trim()
                    if (trimmed.isEmpty()) return@mapNotNull null
                    val firstNewLine = trimmed.indexOf('\n')
                    val header = if (firstNewLine >= 0) trimmed.substring(0, firstNewLine) else trimmed
                    val trace = if (firstNewLine >= 0) trimmed.substring(firstNewLine + 1).takeIf { it.isNotBlank() } else null
                    val parts = header.split(FIELD_SEPARATOR, limit = 5)
                    if (parts.size < 5) return@mapNotNull null
                    val ts = parts[0].toLongOrNull() ?: System.currentTimeMillis()
                    val level = runCatching { AppLogLevel.valueOf(parts[1]) }.getOrDefault(AppLogLevel.INFO)
                    val category = runCatching { AppLogCategory.valueOf(parts[2]) }.getOrDefault(AppLogCategory.DEBUG)
                    val tag = parts[3]
                    val message = parts[4]
                    AppLogEntry(
                        id = idCounter.getAndIncrement(),
                        timestamp = ts,
                        level = level,
                        category = category,
                        tag = tag,
                        message = message,
                        stackTrace = trace,
                    )
                }
            _entries.value = parsed.takeLast(MAX_ENTRIES)
        }
    }

    private fun persistAsync(snapshot: List<AppLogEntry>) {
        val file = logFile ?: return
        ioExecutor.execute {
            runCatching {
                val content = snapshot.joinToString(ENTRY_SEPARATOR) { entry ->
                    val cleanTag = entry.tag.replace('\n', ' ').replace(FIELD_SEPARATOR, " ")
                    val cleanMsg = entry.message.replace('\n', ' ').replace(FIELD_SEPARATOR, " ")
                    val header = listOf(
                        entry.timestamp.toString(),
                        entry.level.name,
                        entry.category.name,
                        cleanTag,
                        cleanMsg,
                    ).joinToString(FIELD_SEPARATOR)
                    if (!entry.stackTrace.isNullOrBlank()) "$header\n${entry.stackTrace}" else header
                }
                file.writeText(content)
            }
        }
    }

    fun inferCategory(tag: String, level: AppLogLevel): AppLogCategory {
        val lower = tag.lowercase(Locale.ROOT)
        return when {
            lower.contains("crash") -> AppLogCategory.CRASH
            lower.contains("player") || lower.contains("musicservice") ||
                lower.contains("exoplayer") || lower.contains("jossred") ||
                lower.contains("playback") || lower.contains("download") -> AppLogCategory.PLAYBACK
            lower.contains("innertube") || lower.contains("youtube") ||
                lower.contains("okhttp") || lower.contains("ktor") ||
                lower.contains("newpipe") || lower.contains("network") ||
                lower.contains("http") -> AppLogCategory.NETWORK
            level == AppLogLevel.ERROR -> AppLogCategory.ERROR
            else -> AppLogCategory.DEBUG
        }
    }

    fun log(
        tag: String,
        message: String,
        level: AppLogLevel = AppLogLevel.INFO,
        category: AppLogCategory = inferCategory(tag, level),
        throwable: Throwable? = null,
    ) {
        val stackTrace = throwable?.let { t ->
            StringWriter().also { sw -> t.printStackTrace(PrintWriter(sw)) }.toString()
        }
        val entry = AppLogEntry(
            id = idCounter.getAndIncrement(),
            timestamp = System.currentTimeMillis(),
            level = level,
            category = category,
            tag = tag.ifBlank { "App" },
            message = message.ifBlank { throwable?.javaClass?.simpleName ?: "(empty)" },
            stackTrace = stackTrace,
        )
        val updated = synchronized(lock) {
            val next = (_entries.value + entry).let { list ->
                if (list.size > MAX_ENTRIES) list.takeLast(MAX_ENTRIES) else list
            }
            _entries.value = next
            next
        }
        if (level == AppLogLevel.ERROR || level == AppLogLevel.WARN || category == AppLogCategory.PLAYBACK) {
            persistAsync(updated)
        }
    }

    fun logException(
        throwable: Throwable,
        tag: String = "Exception",
        category: AppLogCategory = inferCategory(tag, AppLogLevel.ERROR),
    ) {
        val rootCause = generateSequence(throwable) { it.cause }.last()
        val summary = buildString {
            append(throwable.javaClass.simpleName)
            if (!throwable.message.isNullOrBlank()) {
                append(": ").append(throwable.message)
            }
            if (rootCause !== throwable && !rootCause.message.isNullOrBlank()) {
                append(" (root: ").append(rootCause.javaClass.simpleName)
                append(": ").append(rootCause.message).append(")")
            }
        }
        log(
            tag = tag,
            message = summary,
            level = AppLogLevel.ERROR,
            category = category,
            throwable = throwable,
        )
    }

    fun clear(context: Context? = null) {
        synchronized(lock) {
            _entries.value = emptyList()
            val file = logFile ?: context?.let { File(it.applicationContext.filesDir, LOG_FILE_NAME) }
            ioExecutor.execute {
                runCatching { file?.delete() }
            }
        }
    }

    fun exportText(context: Context): String {
        val debugEntries = _entries.value.joinToString("\n\n") { it.formatForExport() }
        val crashFiles = CrashHandler.getCrashLogs(context)
        val crashesText = crashFiles.joinToString("\n\n") { file ->
            runCatching { "=== ${file.name} ===\n${file.readText()}" }.getOrDefault("")
        }
        return buildString {
            appendLine("=== App Debug & Error Logs ===")
            appendLine("Exported: ${formatTimestamp(System.currentTimeMillis())}")
            appendLine()
            if (debugEntries.isNotBlank()) {
                appendLine(debugEntries)
            } else {
                appendLine("(no runtime logs recorded)")
            }
            if (crashesText.isNotBlank()) {
                appendLine()
                appendLine("=== Saved Crash Logs (${crashFiles.size}) ===")
                appendLine(crashesText)
            }
        }
    }

    fun formatTimestamp(timestamp: Long): String {
        return SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date(timestamp))
    }

    class StoreTimberTree : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            val level = when (priority) {
                Log.ERROR, Log.ASSERT -> AppLogLevel.ERROR
                Log.WARN -> AppLogLevel.WARN
                Log.INFO -> AppLogLevel.INFO
                else -> AppLogLevel.DEBUG
            }
            val safeTag = tag ?: "App"
            // Always keep WARN/ERROR/INFO and playback/network DEBUG logs
            val category = inferCategory(safeTag, level)
            if (level == AppLogLevel.DEBUG && category == AppLogCategory.DEBUG) {
                return
            }
            AppLogStore.log(
                tag = safeTag,
                message = message,
                level = level,
                category = category,
                throwable = t,
            )
        }
    }
}
