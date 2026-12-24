package com.plat.osmium.utils

import android.annotation.SuppressLint
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

@SuppressLint("DefaultLocale")
fun fileSizeFormatter(size: Long): String {
    var sizeFloat: Float = size.toFloat()
    var i = 0

    while (sizeFloat > 500f) {
        sizeFloat /= 1024f
        i += 1
    }
    val sizeStr: String
    if (sizeFloat >= 100f) sizeStr = ((sizeFloat / 10f).roundToInt() * 10).toString()
    else if (sizeFloat >= 10f) sizeStr = sizeFloat.roundToInt().toString()
    else if (sizeFloat >= 1f) sizeStr =
        String.format("%.1f", (sizeFloat * 10f).roundToInt().toFloat() / 10f)
    else sizeStr = String.format("%.2f", (sizeFloat * 100f).roundToInt().toFloat() / 100f)

    return String.format(
        "%s %s", sizeStr, when (i) {
            0 -> "B"
            1 -> "kB"
            2 -> "MB"
            3 -> "GB"
            else -> ""
        }
    )
}

fun String.formatPath(): String {
    return pathFormatter(this)
}

fun pathFormatter(path: String): String {
    return path.removePrefix(defaultDir().path + "/")
}

fun Long.formatTimeSeconds(): String {
    val d = this.seconds
    if (d.inWholeDays != 0L) return "${d.inWholeDays} days ${d.inWholeHours % 24}h"
    if (d.inWholeHours != 0L) return "${d.inWholeHours}h ${d.inWholeMinutes % 60}min"
    if (d.inWholeMinutes != 0L) return "${d.inWholeMinutes}min ${d.inWholeSeconds % 60}s"
    if (d.inWholeSeconds != 0L) return "${d.inWholeSeconds}s"
    return "0s"
}