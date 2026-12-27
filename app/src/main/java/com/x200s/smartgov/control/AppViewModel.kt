package com.x200s.smartgov.control

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.x200s.smartgov.control.core.BasicSnapshot
import com.x200s.smartgov.control.core.BasicStateReader
import com.x200s.smartgov.control.core.DaemonClient
import com.x200s.smartgov.control.core.DaemonInstaller
import com.x200s.smartgov.control.core.DaemonState
import com.x200s.smartgov.control.core.OtaClient
import com.x200s.smartgov.control.core.OtaInfo
import com.x200s.smartgov.control.core.POWER_LOG_HEADER
import com.x200s.smartgov.control.core.PowerHistory
import com.x200s.smartgov.control.core.TimelineHistory
import com.x200s.smartgov.control.core.rootShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class HistoryPoint(
    val ts: Long,
    val batteryPct: Int,
    val cpuAvgKHz: Long,
    val powerMw: Long = 0,
    val gpuFreqKHz: Long = 0,
    val effectiveMode: String = "",
    val foregroundPackage: String = "",
    val socTempMilliC: Long = -1,
)
data class AppChoice(val packageName: String, val label: String, val isGame: Boolean = false, val isSystem: Boolean = false, val icon: Bitmap? = null)

data class UiState(
    val appVersion: String = "",
    val appVersionCode: Int = 0,
    val rootChecked: Boolean = false,
    val rootAvailable: Boolean = false,
    val connected: Boolean = false,
    val snapshot: DaemonState? = null,
    val basic: BasicSnapshot? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val errorMsg: String? = null,
    val history: List<HistoryPoint> = emptyList(),
    val timeline: List<HistoryPoint> = emptyList(),
    val lastForeground: String? = null,
    val installedApps: List<AppChoice> = emptyList(),
    val logText: String? = null,
    val powerLogText: String? = null,
    val powerBoundaryTs: Long? = null,
    val otaChecking: Boolean = false,
    val otaDownloading: Boolean = false,
    val otaInfo: OtaInfo? = null,
    val otaError: String? = null,
    val otaMessage: String? = null,
)

class AppViewModel(private val appContext: Context) {
    var state by mutableStateOf(UiState())
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastPowerLoadAt = 0L

    init {
        val packageInfo = try { appContext.packageManager.getPackageInfo(appContext.packageName, 0) } catch (_: Exception) { null }
        state = state.copy(
            appVersion = packageInfo?.versionName ?: "",
            appVersionCode = packageInfo?.longVersionCode?.toInt() ?: 0,
        )
        probe()
    }

    fun probe() {
        scope.launch {
            val root = withContext(Dispatchers.IO) { DaemonInstaller.isRootAvailable() }
            state = state.copy(rootChecked = true, rootAvailable = root)
            if (root) doRefresh() else loadBasic()
        }
    }

    fun refreshState() { scope.launch { doRefresh() } }

    fun loadPowerHistory() { scope.launch { loadPowerHistoryNow() } }

    private suspend fun loadPowerHistoryNow() {
        val resp = withContext(Dispatchers.IO) { DaemonClient.request("getPowerHistory") }
        if (resp?.optBoolean("ok") != true) return
        val data = resp.optJSONObject("data") ?: return
        val csv = data.optString("powerHistoryCsv")
        val all = PowerHistory.parse(csv)
        val since = PowerHistory.sinceLastChargeEnd(all)
        val timelinePoints = TimelineHistory.parse(data.optString("timelineCsv")).map { p ->
            HistoryPoint(ts = p.epochMs, batteryPct = 0, cpuAvgKHz = 0, effectiveMode = p.mode, foregroundPackage = p.foreground)
        }
        state = state.copy(
            history = since.map { p ->
                HistoryPoint(ts = p.epochMs, batteryPct = p.capacity, cpuAvgKHz = 0, powerMw = p.powerMw,
                    effectiveMode = p.mode, foregroundPackage = p.foreground, socTempMilliC = p.socMilliC)
            }.takeLast(7200),
            timeline = if (timelinePoints.isEmpty()) state.timeline else timelinePoints.takeLast(7200),
            powerBoundaryTs = PowerHistory.lastChargeEndTs(all),
            powerLogText = (listOf(POWER_LOG_HEADER) + since.takeLast(120).map { it.toCsv() }).joinToString("\n"),
        )
        lastPowerLoadAt = System.currentTimeMillis()
    }

    private fun snapshotUpdate(snap: DaemonState): UiState {
        val point = HistoryPoint(
            ts = snap.ts,
            batteryPct = snap.batteryPct,
            cpuAvgKHz = snap.cpuCurKHz.average().toLong(),
            powerMw = snap.powerMw,
            gpuFreqKHz = snap.gpuFreqKHz,
            effectiveMode = snap.effectiveMode,
            foregroundPackage = snap.foregroundPackage ?: "",
            socTempMilliC = snap.socTempMilliC,
        )
        val lastHistory = state.history.lastOrNull()
        val charging = snap.batteryStatus.equals("Charging", ignoreCase = true)
        val history = if (charging || (lastHistory != null && lastHistory.ts == snap.ts)) state.history
        else (state.history + point).takeLast(7200)
        val lastTimeline = state.timeline.lastOrNull()
        val timeline = if (lastTimeline != null && lastTimeline.ts == snap.ts) state.timeline
        else (state.timeline + point).takeLast(7200)
        return state.copy(
            connected = true, snapshot = snap, history = history, timeline = timeline,
            lastForeground = snap.foregroundPackage ?: state.lastForeground,
        )
    }

    private suspend fun doRefresh() {
        val resp = withContext(Dispatchers.IO) { DaemonClient.request("getState") }
        val data = DaemonClient.stateData(resp)
        if (data != null) {
            val snap = DaemonState.fromJson(data)
            val basic = withContext(Dispatchers.IO) { BasicStateReader.read(appContext) }
            state = snapshotUpdate(snap).copy(errorMsg = null, basic = basic)
            if (System.currentTimeMillis() - lastPowerLoadAt > 5000) loadPowerHistoryNow()
        } else {
            state = state.copy(connected = false)
            if (state.rootAvailable) loadBasic()
        }
    }

    private fun loadBasic() {
        state = state.copy(basic = BasicStateReader.read(appContext))
    }

    fun refreshBasic() {
        state = state.copy(basic = BasicStateReader.read(appContext))
    }

    fun loadInstalledApps() {
        scope.launch {
            val apps = withContext(Dispatchers.IO) {
                try {
                    val pm = appContext.packageManager
                    pm.getInstalledApplications(0)
                        .map { info ->
                            val icon = try { drawIcon(info.loadIcon(pm)) } catch (_: Exception) { null }
                            AppChoice(
                                info.packageName,
                                pm.getApplicationLabel(info).toString(),
                                (info.flags and android.content.pm.ApplicationInfo.FLAG_IS_GAME) != 0,
                                (info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                                icon,
                            )
                        }
                        .distinctBy { it.packageName }
                        .sortedWith(compareBy<AppChoice> { it.isSystem }.thenBy { it.label.lowercase() })
                } catch (_: Exception) { emptyList<AppChoice>() }
            }
            state = state.copy(installedApps = apps)
        }
    }

    private fun drawIcon(d: Drawable): Bitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, size, size)
        d.draw(Canvas(bmp))
        return bmp
    }

    fun dismissMessage() { state = state.copy(message = null, errorMsg = null) }

    fun call(method: String, params: JSONObject = JSONObject()) {
        scope.launch {
            state = state.copy(busy = true, message = null, errorMsg = null)
            val resp = withContext(Dispatchers.IO) { DaemonClient.request(method, params) }
            state = state.copy(busy = false)
            if (resp?.optBoolean("ok") == true) {
                val data = resp.optJSONObject("data")
                if (data != null && data.has("seq")) {
                    val snap = DaemonState.fromJson(data)
                    state = snapshotUpdate(snap).copy(message = "已保存")
                } else if (data != null && data.has("log")) {
                    state = state.copy(logText = data.optString("log").ifBlank { "（日志为空）" })
                } else if (data != null && data.has("powerLog")) {
                    state = state.copy(powerLogText = data.optString("powerLog").ifBlank { "（暂无功率记录）" })
                } else if (data != null && data.has("powerHistoryCsv")) {
                    val all = PowerHistory.parse(data.optString("powerHistoryCsv"))
                    val since = PowerHistory.sinceLastChargeEnd(all)
                    val timelinePoints = TimelineHistory.parse(data.optString("timelineCsv")).map { p ->
                        HistoryPoint(ts = p.epochMs, batteryPct = 0, cpuAvgKHz = 0, effectiveMode = p.mode, foregroundPackage = p.foreground)
                    }
                    state = state.copy(
                        history = since.map { p -> HistoryPoint(ts = p.epochMs, batteryPct = p.capacity, cpuAvgKHz = 0, powerMw = p.powerMw, effectiveMode = p.mode, foregroundPackage = p.foreground, socTempMilliC = p.socMilliC) }.takeLast(7200),
                        timeline = if (timelinePoints.isEmpty()) state.timeline else timelinePoints.takeLast(7200),
                        powerBoundaryTs = PowerHistory.lastChargeEndTs(all),
                        powerLogText = (listOf(POWER_LOG_HEADER) + since.takeLast(120).map { it.toCsv() }).joinToString("\n"),
                    )
                } else {
                    state = state.copy(message = "已完成")
                }
            } else {
                val err = resp?.optJSONObject("error")
                state = state.copy(errorMsg = "${err?.optString("code") ?: "ERROR"}: ${err?.optString("message") ?: "守护未连接"}")
            }
        }
    }

    fun setEnabled(enabled: Boolean) = call("setEnabled", JSONObject().put("enabled", enabled))
    fun setMode(mode: String) = call("setMode", JSONObject().put("mode", mode))

    fun saveCustomProfile(id: String, profile: JSONObject) =
        call("saveCustomProfile", JSONObject().put("id", id).put("profile", profile))

    fun deleteCustomProfile(id: String) = call("deleteCustomProfile", JSONObject().put("id", id))
    fun setAppRule(pkg: String, mode: String) =
        call("setAppRule", JSONObject().put("package", pkg).put("mode", mode))
    fun clearAppRule(pkg: String) = call("clearAppRule", JSONObject().put("package", pkg))
    fun setActivityRule(activity: String, mode: String) =
        call("setActivityRule", JSONObject().put("activity", activity).put("mode", mode))
    fun clearActivityRule(activity: String) = call("clearActivityRule", JSONObject().put("activity", activity))
    fun setSmartEnabled(enabled: Boolean) = call("setSmartEnabled", JSONObject().put("enabled", enabled))
    fun setStartupGuard(enabled: Boolean) = call("setStartupGuard", JSONObject().put("enabled", enabled))
    fun setSceneOptimization(name: String, enabled: Boolean) =
        call("setSceneOptimization", JSONObject().put("name", name).put("enabled", enabled))
    fun setAppCategory(pkg: String, category: String) =
        call("setAppCategory", JSONObject().put("package", pkg).put("category", category))
    fun clearAppCategory(pkg: String) = call("clearAppCategory", JSONObject().put("package", pkg))
    fun reapply() = call("reapply")
    fun resetBaseline() = call("resetBaseline")
    fun setCoreOnline(core: Int, online: Boolean) = call("setCoreOnline", JSONObject().put("core", core).put("online", online))
    fun clearCoreOverride(core: Int) = call("clearCoreOverride", JSONObject().put("core", core))

    fun checkOta(url: String, channel: String) {
        scope.launch {
            state = state.copy(otaChecking = true, otaError = null, otaInfo = null, otaMessage = null)
            try {
                val info = withContext(Dispatchers.IO) { OtaClient.fetch(url.trim(), channel) }
                if (OtaClient.isNewer(state.appVersionCode, info)) {
                    state = state.copy(otaChecking = false, otaInfo = info, otaMessage = "发现新版本 ${info.versionName}")
                } else {
                    state = state.copy(otaChecking = false, otaInfo = info, otaMessage = "已是最新版本 v${state.appVersion}")
                }
            } catch (e: Exception) {
                state = state.copy(otaChecking = false, otaError = "网络请求失败，请检查 update.json 地址与网络（${e.message ?: "未知错误"}）")
            }
        }
    }

    fun downloadOta() {
        val info = state.otaInfo ?: return
        if (!OtaClient.isNewer(state.appVersionCode, info) || state.otaDownloading) return
        scope.launch {
            state = state.copy(otaDownloading = true, otaError = null, otaMessage = "正在下载 ${info.versionName}…")
            try {
                val file = withContext(Dispatchers.IO) {
                    OtaClient.download(info.apkUrl, java.io.File(appContext.cacheDir, "ota-update.apk"), info.sha256)
                }
                val quoted = "'" + file.absolutePath.replace("'", "'\\''") + "'"
                val (code, out) = withContext(Dispatchers.IO) {
                    rootShell("cp $quoted /data/local/tmp/x200s_control_ota.apk && pm install -r /data/local/tmp/x200s_control_ota.apk", 120)
                }
                state = if (code == 0) state.copy(otaDownloading = false, otaMessage = "已下载并安装 ${info.versionName}：$out")
                else state.copy(otaDownloading = false, otaError = "安装失败：$out", otaMessage = null)
            } catch (e: Exception) {
                state = state.copy(otaDownloading = false, otaError = "下载失败：${e.message ?: "未知错误"}", otaMessage = null)
            }
        }
    }

    fun installDaemon() {
        scope.launch {
            state = state.copy(message = "正在安装调度守护…")
            val msg = withContext(Dispatchers.IO) { DaemonInstaller.install() }
            delay(800)
            state = state.copy(message = msg)
            doRefresh()
        }
    }
}
