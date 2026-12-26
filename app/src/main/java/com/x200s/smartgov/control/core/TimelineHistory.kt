package com.x200s.smartgov.control.core

data class TimelinePoint(val epochMs: Long, val mode: String, val foreground: String) {
    fun toCsv(): String = listOf(epochMs, mode.replace(",", " "), foreground.replace(",", " ")).joinToString(",")
}

object TimelineHistory {
    const val HEADER = "epoch_ms,effective_mode,foreground"

    fun parse(csv: String): List<TimelinePoint> = csv.lineSequence().drop(1).mapNotNull { line ->
        val f = line.split(',', limit = 3)
        if (f.size < 3) return@mapNotNull null
        val epoch = f[0].toLongOrNull() ?: return@mapNotNull null
        TimelinePoint(epoch, f[1].trim(), f[2].trim())
    }.toList()
}
