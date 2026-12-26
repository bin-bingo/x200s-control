package com.x200s.smartgov.control.core

data class PowerPoint(
    val epochMs: Long,
    val status: String,
    val capacity: Int,
    val voltageUv: Long,
    val currentUa: Long,
    val powerMw: Long,
    val batteryMilliC: Long,
    val socMilliC: Long,
    val ddrHz: Long,
    val gpuIndex: Long,
    val mode: String,
    val foreground: String,
) {
    fun toCsv(): String = listOf(
        epochMs, status.replace(",", " "), capacity, voltageUv, currentUa, powerMw,
        if (batteryMilliC >= 0) batteryMilliC.toString() else "",
        if (socMilliC >= 0) socMilliC.toString() else "",
        ddrHz, gpuIndex, mode, foreground.replace(",", " "),
    ).joinToString(",")
}

object PowerHistory {
    fun parse(csv: String): List<PowerPoint> = csv.lineSequence().drop(1).mapNotNull { line ->
        val f = line.split(',', limit = 12)
        if (f.size < 12) return@mapNotNull null
        val epoch = f[0].toLongOrNull() ?: return@mapNotNull null
        PowerPoint(
            epochMs = epoch,
            status = f[1].trim(),
            capacity = f[2].toIntOrNull() ?: -1,
            voltageUv = f[3].toLongOrNull() ?: 0,
            currentUa = f[4].toLongOrNull() ?: 0,
            powerMw = f[5].toLongOrNull() ?: 0,
            batteryMilliC = f[6].toLongOrNull() ?: -1,
            socMilliC = f[7].toLongOrNull() ?: -1,
            ddrHz = f[8].toLongOrNull() ?: 0,
            gpuIndex = f[9].toLongOrNull() ?: 0,
            mode = f[10].trim(),
            foreground = f[11].trim(),
        )
    }.toList()

    /** 上一次“充电中 → 非充电中”的切换点；没有则从整档开头。 */
    fun lastChargeEndIndex(rows: List<PowerPoint>): Int {
        var boundary = 0
        for (i in 1 until rows.size) {
            if (rows[i - 1].status.equals("Charging", ignoreCase = true) &&
                !rows[i].status.equals("Charging", ignoreCase = true)) boundary = i
        }
        return boundary
    }

    fun sinceLastChargeEnd(rows: List<PowerPoint>): List<PowerPoint> {
        val i = lastChargeEndIndex(rows)
        val since = if (i == 0) rows else rows.subList(i, rows.size).toList()
        return since.filterNot { it.status.equals("Charging", ignoreCase = true) }
    }

    fun lastChargeEndTs(rows: List<PowerPoint>): Long? {
        val i = lastChargeEndIndex(rows)
        return if (i == 0) null else rows[i].epochMs
    }

    fun averagePowerMw(rows: List<PowerPoint>): Long =
        if (rows.isEmpty()) 0 else rows.map { kotlin.math.abs(it.powerMw) }.average().toLong()

    fun peakPowerMw(rows: List<PowerPoint>): Long = rows.maxOfOrNull { kotlin.math.abs(it.powerMw) } ?: 0
}
