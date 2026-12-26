package com.x200s.smartgov.control.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import java.io.File

data class ProcLoad(val name: String, val pct: Float)

data class BasicSnapshot(
    val batteryPct: Int = -1,
    val batteryTempC: Float = -1f,
    val memoryAvailMb: Long = -1,
    val memoryTotalMb: Long = -1,
    val uptimeMs: Long = 0,
    val cpuCurKHz: List<Long> = listOf(0, 0, 0),
    val swapTotalMb: Long = -1,
    val swapUsedMb: Long = -1,
    val swapCachedMb: Long = -1,
    val cpuCoreCurKHz: List<Long> = List(8) { 0L },
    val cpuCoreLoads: List<Float> = List(8) { -1f },
    val cpuLoadPct: Float = -1f,
    val topProcesses: List<ProcLoad> = emptyList(),
)

/** 无 root 的只读基础模式：只用 Android 公开 API，不写任何节点。 */
object BasicStateReader {
    fun read(context: Context): BasicSnapshot {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryPct = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        var temp = -1f
        try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1) / 10f
        } catch (_: Exception) { }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val mem = readMemInfo()
        val totalKb = mem["MemTotal"] ?: 0L
        val availKb = mem["MemAvailable"] ?: mem["MemFree"] ?: 0L
        val swapTotalKb = mem["SwapTotal"] ?: 0L
        val swapFreeKb = mem["SwapFree"] ?: 0L
        val (cpuLoad, top) = readTop()
        val coreLoads = readCoreLoads()
        return BasicSnapshot(
            batteryPct = batteryPct,
            batteryTempC = temp,
            memoryAvailMb = if (mi.totalMem > 0) mi.availMem / 1048576 else if (availKb > 0) availKb / 1024 else -1,
            memoryTotalMb = if (mi.totalMem > 0) mi.totalMem / 1048576 else if (totalKb > 0) totalKb / 1024 else -1,
            uptimeMs = SystemClock.elapsedRealtime(),
            cpuCurKHz = readCpuCur(),
            swapTotalMb = if (swapTotalKb > 0) swapTotalKb / 1024 else -1,
            swapUsedMb = if (swapTotalKb > 0) (swapTotalKb - swapFreeKb).coerceAtLeast(0) / 1024 else -1,
            swapCachedMb = (mem["SwapCached"] ?: -1L).let { if (it >= 0) it / 1024 else -1 },
            cpuCoreCurKHz = readCoreCur(),
            cpuCoreLoads = coreLoads,
            cpuLoadPct = cpuLoad,
            topProcesses = top,
        )
    }

    private var lastCoreTicks = emptyMap<Int, LongArray>()

    private fun readProcStat(): List<String> = try {
        val p = ProcessBuilder("su", "-c", "cat /proc/stat").redirectErrorStream(true).start()
        val lines = p.inputStream.bufferedReader().use { it.readLines() }
        p.waitFor()
        lines
    } catch (_: Exception) { emptyList() }

    private fun readCoreLoads(): List<Float> {
        val lines = readProcStat()
        if (lines.isEmpty()) return List(8) { -1f }
        val now = HashMap<Int, LongArray>()
        for (line in lines) {
            if (!line.startsWith("cpu") || line.startsWith("cpu ")) continue
            val parts = line.trim().split(Regex("\\s+"))
            val i = parts[0].removePrefix("cpu").toIntOrNull() ?: continue
            if (i !in 0..7) continue
            val nums = parts.drop(1).mapNotNull { it.toLongOrNull() }
            if (nums.size < 4) continue
            now[i] = nums.toLongArray()
        }
        val out = MutableList(8) { -1f }
        for (i in 0..7) {
            val cur = now[i] ?: continue
            val prev = lastCoreTicks[i]
            if (prev != null && prev.size == cur.size) {
                var total = 0L
                var idle = 0L
                for (j in cur.indices) total += cur[j] - prev[j]
                idle = (cur[3] - prev[3]) + (cur[4] - prev[4])
                if (total > 0) out[i] = ((total - idle).coerceAtLeast(0).toFloat() / total * 100f).coerceIn(0f, 100f)
            }
        }
        lastCoreTicks = now
        return out
    }

    private fun readMemInfo(): Map<String, Long> = try {
        File("/proc/meminfo").readLines().mapNotNull { line ->
            val parts = line.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
            val kb = parts[1].trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull() ?: return@mapNotNull null
            parts[0].trim() to kb
        }.toMap()
    } catch (_: Exception) { emptyMap() }

    private fun readCpuCur(): List<Long> = listOf(
        "/sys/devices/system/cpu/cpufreq/policy0/scaling_cur_freq",
        "/sys/devices/system/cpu/cpufreq/policy4/scaling_cur_freq",
        "/sys/devices/system/cpu/cpufreq/policy7/scaling_cur_freq",
    ).map { p -> try { File(p).readText().trim().toLongOrNull() ?: 0L } catch (_: Exception) { 0L } }

    private fun readCoreCur(): List<Long> = (0..7).map { i ->
        try { File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq").readText().trim().toLongOrNull() ?: 0L }
        catch (_: Exception) { 0L }
    }

    private fun readTop(): Pair<Float, List<ProcLoad>> {
        val commands = listOf(
            arrayOf("su", "-c", "top -b -n 1 -m 20"),
            arrayOf("/system/bin/top", "-b", "-n", "1", "-m", "20"),
        )
        for (cmd in commands) {
            try {
                val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
                val lines = p.inputStream.bufferedReader().use { it.readLines() }
                p.waitFor()
                var load = -1f
                val procs = mutableListOf<ProcLoad>()
                for (line in lines) {
                    val m = Regex("(\\d+)%cpu\\s+.*?(\\d+)%idle").find(line)
                    if (m != null) {
                        val total = m.groupValues[1].toFloatOrNull() ?: 0f
                        val idle = m.groupValues[2].toFloatOrNull() ?: 0f
                        if (total > 0f) load = ((total - idle) / total * 100f).coerceIn(0f, 100f)
                    }
                    val t = line.trim().split(Regex("\\s+"))
                    if (t.size >= 12 && t[0].toIntOrNull() != null) {
                        val pct = t[8].toFloatOrNull() ?: continue
                        val name = t.drop(11).joinToString(" ")
                        if (pct >= 0f && name.isNotBlank() && name != "top" && !name.startsWith("top -b")) {
                            procs.add(ProcLoad(name, pct))
                        }
                    }
                }
                if (load >= 0f || procs.isNotEmpty()) return load to procs.sortedByDescending { it.pct }.take(5)
            } catch (_: Exception) { }
        }
        return -1f to emptyList()
    }
}
