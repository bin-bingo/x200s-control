package com.x200s.smartgov.control.core

import org.json.JSONObject
import java.io.File

object ConfigPaths {
    const val DIR = "/data/adb/x200s_control"
    const val CONFIG = "$DIR/config.json"
    const val STATE = "$DIR/state.json"
    const val ORIGINAL = "$DIR/original.json"
    const val LOG = "$DIR/daemon.log"
    const val POWER_LOG = "$DIR/power_log.csv"
    const val TIMELINE_LOG = "$DIR/timeline_log.csv"
    const val PID = "$DIR/daemon.pid"
}

const val POWER_LOG_HEADER =
    "epoch_ms,status,capacity,voltage_uv,current_ua,power_mw,battery_milli_c,soc_milli_c,ddr_hz,gpu_index,mode,foreground"

class ConfigStore(private val dir: File = File(ConfigPaths.DIR)) {
    val configFile = File(dir, "config.json")
    val stateFile = File(dir, "state.json")
    val originalFile = File(dir, "original.json")
    val logFile = File(dir, "daemon.log")
    val powerLogFile = File(dir, "power_log.csv")
    val timelineLogFile = File(dir, "timeline_log.csv")
    val pidFile = File(dir, "daemon.pid")

    fun ensureDir(): Boolean = dir.exists() || dir.mkdirs()

    fun load(): ControlConfig = try {
        if (configFile.exists()) ControlConfig.fromJson(JSONObject(configFile.readText())) else ControlConfig()
    } catch (_: Exception) {
        ControlConfig()
    }

    fun save(config: ControlConfig): Boolean = atomicWrite(configFile, config.toJson().toString())

    fun saveState(state: DaemonState): Boolean = atomicWrite(stateFile, state.toJson().toString())

    fun loadState(): DaemonState? = try {
        if (stateFile.exists()) DaemonState.fromJson(JSONObject(stateFile.readText())) else null
    } catch (_: Exception) { null }

    fun saveOriginal(original: JSONObject): Boolean = atomicWrite(originalFile, original.toString())

    fun loadOriginal(): JSONObject? = try {
        if (originalFile.exists()) JSONObject(originalFile.readText()) else null
    } catch (_: Exception) { null }

    fun appendLog(message: String) {
        try {
            dir.mkdirs()
            logFile.appendText("[${System.currentTimeMillis()}] $message\n")
        } catch (_: Exception) { }
    }

    fun readLogTail(maxLines: Int = 80): String = try {
        if (!logFile.exists()) "" else logFile.readLines().takeLast(maxLines).joinToString("\n")
    } catch (_: Exception) { "" }

    fun appendPowerRecord(s: DaemonState) {
        if (s.batteryStatus.equals("Charging", ignoreCase = true) &&
            lastPowerStatus()?.equals("Charging", ignoreCase = true) == true) return
        try {
            dir.mkdirs()
            if (!powerLogFile.exists() || powerLogFile.length() == 0L) powerLogFile.appendText(POWER_LOG_HEADER + "\n")
            val batteryMilliC = if (s.batteryTempC >= 0f) (s.batteryTempC * 1000).toLong().toString() else ""
            val socMilliC = if (s.socTempMilliC >= 0L) s.socTempMilliC.toString() else ""
            val foreground = (s.foregroundPackage ?: "").replace(",", " ")
            val row = listOf(
                s.ts, s.batteryStatus.replace(",", " "), s.batteryPct, s.batteryVoltageUv,
                s.batteryCurrentUa, s.powerMw, batteryMilliC, socMilliC, s.ddrCur,
                s.gpuCur, s.effectiveMode, foreground,
            ).joinToString(",")
            powerLogFile.appendText(row + "\n")
            if (powerLogFile.length() > 1_500_000L) trimPowerLog()
        } catch (_: Exception) { }
    }

    private fun lastPowerStatus(): String? = try {
        if (!powerLogFile.exists() || powerLogFile.length() == 0L) null
        else powerLogFile.readLines().lastOrNull { it.isNotBlank() }?.split(',', limit = 12)?.getOrNull(1)?.trim()
    } catch (_: Exception) { null }

    fun readPowerLogTail(maxLines: Int = 120): String = try {
        if (!powerLogFile.exists()) "" else powerLogFile.readLines().takeLast(maxLines).joinToString("\n")
    } catch (_: Exception) { "" }

    fun readPowerLogSinceLastCharge(maxRows: Int = 7200): String = try {
        if (!powerLogFile.exists()) "" else {
            val rows = PowerHistory.sinceLastChargeEnd(PowerHistory.parse(powerLogFile.readText())).takeLast(maxRows)
            (listOf(POWER_LOG_HEADER) + rows.map { it.toCsv() }).joinToString("\n")
        }
    } catch (_: Exception) { "" }

    fun appendTimelineRecord(s: DaemonState) {
        try {
            dir.mkdirs()
            if (!timelineLogFile.exists() || timelineLogFile.length() == 0L) timelineLogFile.appendText(TimelineHistory.HEADER + "\n")
            timelineLogFile.appendText(listOf(s.ts, s.effectiveMode, (s.foregroundPackage ?: "").replace(",", " ")).joinToString(",") + "\n")
            if (timelineLogFile.length() > 1_500_000L) trimTimelineLog()
        } catch (_: Exception) { }
    }

    fun readTimelineLog(maxRows: Int = 7200): String = try {
        if (!timelineLogFile.exists()) "" else timelineLogFile.readLines().takeLast(maxRows).joinToString("\n")
    } catch (_: Exception) { "" }

    private fun trimTimelineLog() {
        try {
            val lines = timelineLogFile.readLines()
            if (lines.size > 7201) timelineLogFile.writeText((lines.take(1) + lines.takeLast(7200)).joinToString("\n") + "\n")
        } catch (_: Exception) { }
    }

    private fun trimPowerLog() {
        try {
            val lines = powerLogFile.readLines()
            if (lines.size > 7201) {
                val kept = lines.take(1) + lines.takeLast(7200)
                powerLogFile.writeText(kept.joinToString("\n") + "\n")
            }
        } catch (_: Exception) { }
    }

    private fun atomicWrite(target: File, text: String): Boolean {
        return try {
            if (!dir.exists()) dir.mkdirs()
            val tmp = File(dir, target.name + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(target)) {
                target.delete()
                if (!tmp.renameTo(target)) return false
            }
            true
        } catch (_: Exception) { false }
    }
}
