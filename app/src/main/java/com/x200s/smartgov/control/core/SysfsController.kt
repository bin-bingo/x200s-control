package com.x200s.smartgov.control.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ProcessIdentity(val pid: Int, val startTicks: Long)

class SysfsController(private val root: String = "") {
    private val cpuPolicies = listOf(
        "/sys/devices/system/cpu/cpufreq/policy0",
        "/sys/devices/system/cpu/cpufreq/policy4",
        "/sys/devices/system/cpu/cpufreq/policy7",
    )
    private val gpuUpbound = "/sys/kernel/ged/hal/custom_upbound_gpu_freq"
    private val gpuFreqPath = "/sys/kernel/ged/hal/current_freqency"
    private val gpuUtilPath = "/sys/kernel/ged/hal/gpu_utilization"
    private val ddrDir = "/sys/class/devfreq/mtk-dvfsrc-devfreq"
    private val cpusetFg = "/dev/cpuset/foreground/cpus"
    private val cpusetTop = "/dev/cpuset/top-app/cpus"
    private var lastCpuTotalTicks = -1L
    private var lastCpuIdleTicks = -1L

    private fun file(path: String) = File(root + path)
    private fun readText(path: String): String? = try {
        file(path).takeIf { it.exists() }?.readText()?.trim()?.takeIf { it.isNotEmpty() }
    } catch (_: Exception) { null }
    private fun readLongOr(path: String, fallback: Long = 0L): Long = readText(path)?.toLongOrNull() ?: fallback
    private fun readFirstLong(path: String): Long {
        val first = readText(path)?.lineSequence()?.firstOrNull()?.trim() ?: return 0L
        return first.split(Regex("\\s+")).lastOrNull()?.toLongOrNull() ?: 0L
    }

    fun readCpuCur(): List<Long> = cpuPolicies.map { p -> readLongOr("$p/scaling_cur_freq") }
    fun readCpuMin(): List<Long> = cpuPolicies.map { p -> readLongOr("$p/scaling_min_freq") }
    fun readCpuMax(): List<Long> = cpuPolicies.map { p -> readLongOr("$p/scaling_max_freq") }
    fun readGpuCur(): Long = readFirstLong(gpuUpbound)
    fun readGpuFreqKHz(): Long = readFirstLong(gpuFreqPath)
    fun readGpuLoadPct(): Int {
        val first = readText(gpuUtilPath)?.split(Regex("\\s+"))?.firstOrNull()?.toIntOrNull() ?: return -1
        return first.coerceIn(0, 100)
    }
    fun readDdrCur(): Long = readLongOr("$ddrDir/cur_freq")
    fun readBatteryPct(): Int = readLongOr("/sys/class/power_supply/battery/capacity", -1L).toInt()
    fun readBatteryTempC(): Float {
        val raw = readLongOr("/sys/class/power_supply/battery/temp", -1L)
        return if (raw > 0) raw / 10f else -1f
    }
    fun readBatteryStatus(): String = readText("/sys/class/power_supply/battery/status") ?: ""
    fun readBatteryCurrentUa(): Long = readLongOr("/sys/class/power_supply/battery/current_now")
    fun readBatteryVoltageUv(): Long = readLongOr("/sys/class/power_supply/battery/voltage_now")
    fun readSocTempMilliC(): Long {
        val zones = file("/sys/class/thermal").listFiles()?.filter {
            it.isDirectory && it.name.startsWith("thermal_zone")
        } ?: return -1L
        val samples = zones.mapNotNull { z ->
            try {
                val type = File(z, "type").readText().trim()
                val raw = File(z, "temp").readText().trim().toLongOrNull() ?: return@mapNotNull null
                type to raw
            } catch (_: Exception) { null }
        }
        return samples.firstOrNull { it.first.equals("soc_max", ignoreCase = true) && it.second in 0..200000 }?.second
            ?: samples.firstOrNull { it.first.contains("soc", ignoreCase = true) && it.second in 0..200000 }?.second
            ?: -1L
    }
    fun readCoreOnline(): List<Boolean> = (0..7).map { readLongOr("/sys/devices/system/cpu/cpu$it/online", 1L) == 1L }
    fun readScreenOn(): Boolean {
        val brightness = readLongOr("/sys/class/leds/lcd-backlight/brightness", -1L)
        if (brightness >= 0L) return brightness > 0L
        return try {
            val p = ProcessBuilder("dumpsys", "power").redirectErrorStream(true).start()
            val line = p.inputStream.bufferedReader().use { r -> r.lineSequence().firstOrNull { it.contains("mWakefulness=") } }
            p.waitFor()
            line?.let { !it.contains("Asleep") && !it.contains("Dozing") } ?: true
        } catch (_: Exception) { true }
    }

    /** 进程年龄：/proc/<pid>/stat 的 starttime 字段（22）与 /proc/uptime 比较；USER_HZ=100。 */
    fun readProcessAgeMs(packageName: String): Long? {
        val uptime = readText("/proc/uptime")?.split(Regex("\\s+"))?.firstOrNull()?.toDoubleOrNull() ?: return null
        val pids = file("/proc").listFiles()?.filter { it.isDirectory && it.name.all(Char::isDigit) } ?: return null
        for (d in pids) {
            val cmd = try { File(d, "cmdline").readText().replace("\u0000", " ").trim() } catch (_: Exception) { continue }
            if (cmd.substringBefore(' ') != packageName) continue
            val stat = try { File(d, "stat").readText() } catch (_: Exception) { continue }
            return parseProcessAgeMs(stat, uptime)
        }
        return null
    }

    /** 全量 /proc 进程表：包名 -> (pid, starttime)。每 tick 与上一 tick 比较，新身份才算冷启动。 */
    fun readProcessTable(): Map<String, ProcessIdentity> {
        val dirs = file("/proc").listFiles()?.filter { it.isDirectory && it.name.all(Char::isDigit) } ?: return emptyMap()
        val out = HashMap<String, ProcessIdentity>()
        for (d in dirs) {
            val cmd = try { File(d, "cmdline").readText().replace("\u0000", " ").trim() } catch (_: Exception) { continue }
            val name = cmd.substringBefore(' ')
            if (name.isEmpty() || name.contains(':')) continue
            val pid = d.name.toIntOrNull() ?: continue
            val stat = try { File(d, "stat").readText() } catch (_: Exception) { continue }
            val start = parseStartTicks(stat) ?: continue
            out[name] = ProcessIdentity(pid, start)
        }
        return out
    }

    /** 全系统 CPU 负载差分（/proc/stat），两次 tick 之间；首次采样返回 -1。 */
    fun readCpuLoadPct(): Float {
        val line = try { file("/proc/stat").readText().lineSequence().firstOrNull { it.startsWith("cpu ") } } catch (_: Exception) { null }
            ?: return -1f
        val v = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (v.size < 4) return -1f
        val total = v.sum()
        val idle = v[3] + (v.getOrNull(4) ?: 0L)
        val pt = lastCpuTotalTicks
        val pi = lastCpuIdleTicks
        lastCpuTotalTicks = total
        lastCpuIdleTicks = idle
        if (pt < 0 || total <= pt) return -1f
        return ((total - pt - (idle - pi)) * 100f / (total - pt)).coerceIn(0f, 100f)
    }

    /** 当前 topResumedActivity 的首帧是否已完成。只在冷启动窗口内轮询，窗口最长 5 秒。 */
    fun isActivityFirstFrame(packageName: String): Boolean {
        val dump = try {
            val p = ProcessBuilder("dumpsys", "activity", "activities").redirectErrorStream(true).start()
            val text = p.inputStream.bufferedReader().use { it.readText() }
            p.waitFor()
            text
        } catch (_: Exception) { return false }
        return parseActivityFirstFrame(dump, packageName)
    }

    companion object {
        internal fun parseStartTicks(stat: String): Long? =
            stat.substringAfterLast(')').trim().split(Regex("\\s+")).getOrNull(19)?.toLongOrNull()

        internal fun parseActivityFirstFrame(dump: String, packageName: String): Boolean {
            val line = dump.lineSequence().firstOrNull { it.contains("topResumedActivity") && it.contains(packageName) }
                ?: return false
            val tail = dump.substring(dump.indexOf(line)).take(8000).lowercase()
            return tail.contains("alldrawn=true") && tail.contains("nowvisible=true")
        }

        internal fun parseProcessAgeMs(stat: String, uptimeSec: Double): Long? {
            val startTicks = parseStartTicks(stat) ?: return null
            val nowTicks = (uptimeSec * 100.0).toLong()
            return ((nowTicks - startTicks).coerceAtLeast(0L) * 10L)
        }

        fun computePowerMw(status: String, voltageUv: Long, currentUa: Long): Long {
            if (voltageUv <= 0 || currentUa == 0L) return 0L
            val raw = (kotlin.math.abs(voltageUv) * kotlin.math.abs(currentUa) + 500_000_000L) / 1_000_000_000L
            return when (status.trim()) {
                "Charging" -> raw
                "Discharging" -> -raw
                "Full", "Not charging", "Not Charging" -> 0L
                else -> if (currentUa < 0) -raw else raw
            }
        }
    }

    fun snapDdrMin(target: Long): Long {
        val raw = readText("$ddrDir/available_frequencies") ?: return target
        val freqs = raw.split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }.sorted()
        if (freqs.isEmpty()) return target
        return freqs.firstOrNull { it >= target } ?: freqs.last()
    }

    private fun write(path: String, value: String, errors: MutableList<String>) {
        try {
            val f = file(path)
            f.parentFile?.mkdirs()
            f.writeText(value)
        } catch (e: Exception) {
            errors.add("$path: ${e.message ?: "write failed"}")
        }
    }

    fun apply(profile: ModeProfile): String? {
        val errors = mutableListOf<String>()
        for (i in 0..2) {
            write("${cpuPolicies[i]}/scaling_max_freq", profile.cpuMax[i].toString(), errors)
            write("${cpuPolicies[i]}/scaling_min_freq", profile.cpuMin[i].toString(), errors)
        }
        write(gpuUpbound, profile.gpuMax.toString(), errors)
        write("$ddrDir/min_freq", snapDdrMin(profile.ddrMin).toString(), errors)
        write(cpusetFg, profile.cpusetForeground, errors)
        write(cpusetTop, profile.cpusetTopApp, errors)
        write("/sys/devices/system/cpu/cpu6/online", if (profile.core6Online) "1" else "0", errors)
        write("/sys/devices/system/cpu/cpu7/online", if (profile.core7Online) "1" else "0", errors)
        return if (errors.isEmpty()) null else errors.joinToString("; ")
    }

    fun captureOriginal(): JSONObject = JSONObject()
        .put("cpuMin", JSONArray(readCpuMin()))
        .put("cpuMax", JSONArray(readCpuMax()))
        .put("gpuMax", readGpuCur())
        .put("ddrMin", readLongOr("$ddrDir/min_freq"))
        .put("cpusetForeground", readText(cpusetFg) ?: "0-7")
        .put("cpusetTopApp", readText(cpusetTop) ?: "0-7")
        .put("core6Online", readLongOr("/sys/devices/system/cpu/cpu6/online", 1L) == 1L)
        .put("core7Online", readLongOr("/sys/devices/system/cpu/cpu7/online", 1L) == 1L)

    fun restoreOriginal(o: JSONObject): String? {
        val errors = mutableListOf<String>()
        val mins = o.optJSONArray("cpuMin") ?: JSONArray()
        val maxs = o.optJSONArray("cpuMax") ?: JSONArray()
        for (i in 0 until minOf(3, mins.length(), maxs.length())) {
            write("${cpuPolicies[i]}/scaling_max_freq", maxs.optLong(i).toString(), errors)
            write("${cpuPolicies[i]}/scaling_min_freq", mins.optLong(i).toString(), errors)
        }
        write(gpuUpbound, o.optLong("gpuMax").toString(), errors)
        write("$ddrDir/min_freq", o.optLong("ddrMin").toString(), errors)
        write(cpusetFg, o.optString("cpusetForeground", "0-7"), errors)
        write(cpusetTop, o.optString("cpusetTopApp", "0-7"), errors)
        write("/sys/devices/system/cpu/cpu6/online", if (o.optBoolean("core6Online", true)) "1" else "0", errors)
        write("/sys/devices/system/cpu/cpu7/online", if (o.optBoolean("core7Online", true)) "1" else "0", errors)
        return if (errors.isEmpty()) null else errors.joinToString("; ")
    }
}
