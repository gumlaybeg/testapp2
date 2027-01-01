package io.github.gumlaybeg.op.ui.utils

import kotlin.math.max
import kotlin.math.roundToInt

private val GOOGLE_WH_REGEX =
    Regex("^(https://(?:lh\\d+|yt3)\\.googleusercontent\\.com/.+?)=w(\\d+)-h(\\d+)(.*)$")
private val GOOGLE_S_REGEX =
    Regex("^(https://(?:lh\\d+\\.googleusercontent\\.com|yt3\\.googleusercontent\\.com|yt3\\.ggpht\\.com)/.+?)=s(\\d+)(.*)$")

fun String.resize(
    width: Int? = null,
    height: Int? = null,
): String {
    if (width == null && height == null) return this
    GOOGLE_WH_REGEX.matchEntire(this)?.groupValues?.let { group ->
        val base = group[1]
        val origW = group[2].toIntOrNull() ?: return@let
        val origH = group[3].toIntOrNull() ?: return@let
        val suffix = group[4]
        if (origW <= 0 || origH <= 0) return@let
        var w = width
        var h = height
        if (w != null && h == null) h = (origH.toFloat() * w / origW).roundToInt().coerceAtLeast(1)
        if (w == null && h != null) w = (origW.toFloat() * h / origH).roundToInt().coerceAtLeast(1)
        val cleanSuffix = suffix.ifEmpty { "-l90-rj" }
        return "$base=w$w-h$h$cleanSuffix"
    }
    GOOGLE_S_REGEX.matchEntire(this)?.groupValues?.let { group ->
        val base = group[1]
        val suffix = group[3]
        return "$base=s${width ?: height}$suffix"
    }
    return this
}

/**
 * Upgrades low-resolution Google / YouTube Music thumbnail URLs (e.g. w120, w226, w544, s120)
 * up to [targetSize] on the longest edge while preserving original aspect ratio and flags.
 */
fun String.upgradeThumbnailUrl(targetSize: Int = 1200): String {
    if (targetSize <= 0) return this
    GOOGLE_WH_REGEX.matchEntire(this)?.groupValues?.let { group ->
        val base = group[1]
        val origW = group[2].toIntOrNull() ?: return this
        val origH = group[3].toIntOrNull() ?: return this
        val suffix = group[4]
        val maxEdge = max(origW, origH)
        if (maxEdge <= 0 || maxEdge >= targetSize) return this
        val scale = targetSize.toFloat() / maxEdge
        val newW = if (origW == origH) targetSize else (origW * scale).roundToInt().coerceAtLeast(1)
        val newH = if (origW == origH) targetSize else (origH * scale).roundToInt().coerceAtLeast(1)
        val cleanSuffix = if (suffix.isEmpty()) "-l90-rj" else suffix
        return "$base=w$newW-h$newH$cleanSuffix"
    }
    GOOGLE_S_REGEX.matchEntire(this)?.groupValues?.let { group ->
        val base = group[1]
        val origS = group[2].toIntOrNull() ?: return this
        val suffix = group[3]
        if (origS <= 0 || origS >= targetSize) return this
        return "$base=s$targetSize$suffix"
    }
    return this
}
