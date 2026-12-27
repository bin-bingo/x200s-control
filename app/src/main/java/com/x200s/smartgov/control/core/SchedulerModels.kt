package com.x200s.smartgov.control.core

import org.json.JSONArray
import org.json.JSONObject

data class ModeProfile(
    val cpuMin: List<Long>,
    val cpuMax: List<Long>,
    val gpuMax: Int,
    val ddrMin: Long,
    val cpusetForeground: String,
    val cpusetTopApp: String,
    val core6Online: Boolean,
    val core7Online: Boolean,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("cpuMin", JSONArray(cpuMin))
        .put("cpuMax", JSONArray(cpuMax))
        .put("gpuMax", gpuMax)
        .put("ddrMin", ddrMin)
        .put("cpusetForeground", cpusetForeground)
        .put("cpusetTopApp", cpusetTopApp)
        .put("core6Online", core6Online)
        .put("core7Online", core7Online)

    companion object {
        fun fromJson(o: JSONObject): ModeProfile {
            val min = o.getJSONArray("cpuMin")
            val max = o.getJSONArray("cpuMax")
            if (min.length() != 3 || max.length() != 3) throw org.json.JSONException("cpuMin/cpuMax must have 3 items")
            return ModeProfile(
                cpuMin = (0 until min.length()).map { min.getLong(it) },
                cpuMax = (0 until max.length()).map { max.getLong(it) },
                gpuMax = o.getInt("gpuMax"),
                ddrMin = o.getLong("ddrMin"),
                cpusetForeground = o.getString("cpusetForeground"),
                cpusetTopApp = o.getString("cpusetTopApp"),
                core6Online = o.getBoolean("core6Online"),
                core7Online = o.getBoolean("core7Online"),
            )
        }
    }
}

data class ControlConfig(
    val enabled: Boolean = false,
    val activeMode: String = "balance",
    val customProfiles: Map<String, ModeProfile> = linkedMapOf(),
    val appRules: Map<String, String> = linkedMapOf(),
    val activityRules: Map<String, String> = linkedMapOf(),
    val smartEnabled: Boolean = true,
    val sceneCamera: Boolean = true,
    val sceneShortVideo: Boolean = true,
    val sceneMusic: Boolean = true,
    val sceneGame: Boolean = true,
    val appCategories: Map<String, String> = linkedMapOf(),
    val startupGuard: Boolean = true,
    val startupGuardMs: Long = 5000L,
    val core6Override: Boolean? = null,
    val core7Override: Boolean? = null,
) {
    fun toJson(): JSONObject {
        val custom = JSONObject()
        customProfiles.forEach { (id, p) -> custom.put(id, p.toJson()) }
        return JSONObject()
            .put("schemaVersion", 1)
            .put("enabled", enabled)
            .put("activeMode", activeMode)
            .put("customProfiles", custom)
            .put("appRules", JSONObject(appRules))
            .put("activityRules", JSONObject(activityRules))
            .put("appCategories", JSONObject(appCategories))
            .put("smartEnabled", smartEnabled)
            .put("sceneCamera", sceneCamera)
            .put("sceneShortVideo", sceneShortVideo)
            .put("sceneMusic", sceneMusic)
            .put("sceneGame", sceneGame)
            .put("startupGuard", startupGuard)
            .put("startupGuardMs", startupGuardMs)
            .put("core6Override", core6Override ?: JSONObject.NULL)
            .put("core7Override", core7Override ?: JSONObject.NULL)
    }

    companion object {
        fun fromJson(o: JSONObject): ControlConfig {
            val custom = linkedMapOf<String, ModeProfile>()
            o.optJSONObject("customProfiles")?.let { jo ->
                for (id in jo.keys()) custom[id] = ModeProfile.fromJson(jo.getJSONObject(id))
            }
            val apps = linkedMapOf<String, String>()
            o.optJSONObject("appRules")?.let { jo -> for (key in jo.keys()) apps[key] = jo.getString(key) }
            val acts = linkedMapOf<String, String>()
            o.optJSONObject("activityRules")?.let { jo -> for (key in jo.keys()) acts[key] = jo.getString(key) }
            val cats = linkedMapOf<String, String>()
            o.optJSONObject("appCategories")?.let { jo -> for (key in jo.keys()) cats[key] = jo.getString(key) }
            return ControlConfig(
                enabled = o.optBoolean("enabled", false),
                activeMode = o.optString("activeMode", "balance"),
                customProfiles = custom,
                appRules = apps,
                activityRules = acts,
                smartEnabled = o.optBoolean("smartEnabled", true),
                sceneCamera = o.optBoolean("sceneCamera", true),
                sceneShortVideo = o.optBoolean("sceneShortVideo", true),
                sceneMusic = o.optBoolean("sceneMusic", true),
                sceneGame = o.optBoolean("sceneGame", true),
                appCategories = cats,
                startupGuard = o.optBoolean("startupGuard", true),
                startupGuardMs = o.optLong("startupGuardMs", 5000L),
                core6Override = if (o.isNull("core6Override")) null else o.optBoolean("core6Override", false),
                core7Override = if (o.isNull("core7Override")) null else o.optBoolean("core7Override", false),
            )
        }
    }
}

data class DaemonState(
    val seq: Long = 0,
    val ts: Long = System.currentTimeMillis(),
    val enabled: Boolean = false,
    val smartEnabled: Boolean = true,
    val sceneCamera: Boolean = true,
    val sceneShortVideo: Boolean = true,
    val sceneMusic: Boolean = true,
    val sceneGame: Boolean = true,
    val sceneApplied: String = "",
    val inactiveApplied: Boolean = false,
    val gameScope: Boolean = false,
    val startupGuard: Boolean = true,
    val startupGuardMs: Long = 5000L,
    val startupGuardActive: Boolean = false,
    val startupGuardTier: Int = 0,
    val startupGuardRemainMs: Long = 0,
    val activeMode: String = "balance",
    val effectiveMode: String = "balance",
    val foregroundPackage: String? = null,
    val foregroundActivity: String? = null,
    val cpuCurKHz: List<Long> = listOf(0, 0, 0),
    val cpuMinKHz: List<Long> = listOf(0, 0, 0),
    val cpuMaxKHz: List<Long> = listOf(0, 0, 0),
    val gpuCur: Long = 0,
    val gpuFreqKHz: Long = 0,
    val gpuLoadPct: Int = -1,
    val ddrCur: Long = 0,
    val batteryPct: Int = -1,
    val batteryTempC: Float = -1f,
    val batteryStatus: String = "",
    val batteryCurrentUa: Long = 0,
    val batteryVoltageUv: Long = 0,
    val powerMw: Long = 0,
    val socTempMilliC: Long = -1,
    val coreOnline: List<Boolean> = List(8) { true },
    val core6Override: Boolean? = null,
    val core7Override: Boolean? = null,
    val uptimeMs: Long = 0,
    val lastError: String? = null,
    val customProfiles: Map<String, ModeProfile> = emptyMap(),
    val appRules: Map<String, String> = emptyMap(),
    val activityRules: Map<String, String> = emptyMap(),
    val appCategories: Map<String, String> = emptyMap(),
) {
    fun toJson(): JSONObject {
        val custom = JSONObject()
        customProfiles.forEach { (id, p) -> custom.put(id, p.toJson()) }
        return JSONObject()
            .put("seq", seq)
            .put("ts", ts)
            .put("enabled", enabled)
            .put("smartEnabled", smartEnabled)
            .put("sceneCamera", sceneCamera)
            .put("sceneShortVideo", sceneShortVideo)
            .put("sceneMusic", sceneMusic)
            .put("sceneGame", sceneGame)
            .put("sceneApplied", sceneApplied)
            .put("inactiveApplied", inactiveApplied)
            .put("gameScope", gameScope)
            .put("startupGuard", startupGuard)
            .put("startupGuardMs", startupGuardMs)
            .put("startupGuardActive", startupGuardActive)
            .put("startupGuardTier", startupGuardTier)
            .put("startupGuardRemainMs", startupGuardRemainMs)
            .put("activeMode", activeMode)
            .put("effectiveMode", effectiveMode)
            .put("foregroundPackage", foregroundPackage ?: JSONObject.NULL)
            .put("foregroundActivity", foregroundActivity ?: JSONObject.NULL)
            .put("cpuCurKHz", JSONArray(cpuCurKHz))
            .put("cpuMinKHz", JSONArray(cpuMinKHz))
            .put("cpuMaxKHz", JSONArray(cpuMaxKHz))
            .put("gpuCur", gpuCur)
            .put("gpuFreqKHz", gpuFreqKHz)
            .put("gpuLoadPct", gpuLoadPct)
            .put("ddrCur", ddrCur)
            .put("batteryPct", batteryPct)
            .put("batteryTempC", batteryTempC)
            .put("batteryStatus", batteryStatus)
            .put("batteryCurrentUa", batteryCurrentUa)
            .put("batteryVoltageUv", batteryVoltageUv)
            .put("powerMw", powerMw)
            .put("socTempMilliC", socTempMilliC)
            .put("coreOnline", JSONArray(coreOnline))
            .put("core6Override", core6Override ?: JSONObject.NULL)
            .put("core7Override", core7Override ?: JSONObject.NULL)
            .put("uptimeMs", uptimeMs)
            .put("lastError", lastError ?: JSONObject.NULL)
            .put("customProfiles", custom)
            .put("appRules", JSONObject(appRules))
            .put("activityRules", JSONObject(activityRules))
            .put("appCategories", JSONObject(appCategories))
    }

    companion object {
        fun fromJson(o: JSONObject): DaemonState {
            fun longs(key: String): List<Long> {
                val a = o.optJSONArray(key) ?: return listOf(0, 0, 0)
                return (0 until a.length()).map { a.optLong(it, 0) }
            }
            val custom = linkedMapOf<String, ModeProfile>()
            o.optJSONObject("customProfiles")?.let { jo -> for (id in jo.keys()) custom[id] = ModeProfile.fromJson(jo.getJSONObject(id)) }
            val apps = linkedMapOf<String, String>()
            o.optJSONObject("appRules")?.let { jo -> for (k in jo.keys()) apps[k] = jo.getString(k) }
            val acts = linkedMapOf<String, String>()
            o.optJSONObject("activityRules")?.let { jo -> for (k in jo.keys()) acts[k] = jo.getString(k) }
            val cats = linkedMapOf<String, String>()
            o.optJSONObject("appCategories")?.let { jo -> for (k in jo.keys()) cats[k] = jo.getString(k) }
            fun text(key: String): String? = if (o.isNull(key)) null else o.optString(key, "").ifBlank { null }
            return DaemonState(
                seq = o.optLong("seq", 0), ts = o.optLong("ts", 0),
                enabled = o.optBoolean("enabled", false),
                smartEnabled = o.optBoolean("smartEnabled", true),
                sceneCamera = o.optBoolean("sceneCamera", true),
                sceneShortVideo = o.optBoolean("sceneShortVideo", true),
                sceneMusic = o.optBoolean("sceneMusic", true),
                sceneGame = o.optBoolean("sceneGame", true),
                sceneApplied = o.optString("sceneApplied", ""),
                inactiveApplied = o.optBoolean("inactiveApplied", false),
                gameScope = o.optBoolean("gameScope", false),
                startupGuard = o.optBoolean("startupGuard", true),
                startupGuardMs = o.optLong("startupGuardMs", 5000L),
                startupGuardActive = o.optBoolean("startupGuardActive", false),
                startupGuardTier = o.optInt("startupGuardTier", 0),
                startupGuardRemainMs = o.optLong("startupGuardRemainMs", 0),
                activeMode = o.optString("activeMode", "balance"),
                effectiveMode = o.optString("effectiveMode", "balance"),
                foregroundPackage = text("foregroundPackage"),
                foregroundActivity = text("foregroundActivity"),
                cpuCurKHz = longs("cpuCurKHz"), cpuMinKHz = longs("cpuMinKHz"), cpuMaxKHz = longs("cpuMaxKHz"),
                gpuCur = o.optLong("gpuCur", 0), gpuFreqKHz = o.optLong("gpuFreqKHz", 0), gpuLoadPct = o.optInt("gpuLoadPct", -1),
                ddrCur = o.optLong("ddrCur", 0),
                batteryPct = o.optInt("batteryPct", -1), uptimeMs = o.optLong("uptimeMs", 0),
                batteryTempC = o.optDouble("batteryTempC", -1.0).toFloat(),
                batteryStatus = o.optString("batteryStatus", ""),
                batteryCurrentUa = o.optLong("batteryCurrentUa", 0),
                batteryVoltageUv = o.optLong("batteryVoltageUv", 0),
                powerMw = o.optLong("powerMw", 0),
                socTempMilliC = o.optLong("socTempMilliC", -1),
                coreOnline = o.optJSONArray("coreOnline")?.let { a -> (0 until a.length()).map { a.optBoolean(it, true) } } ?: List(8) { true },
                core6Override = if (o.isNull("core6Override")) null else o.optBoolean("core6Override", false),
                core7Override = if (o.isNull("core7Override")) null else o.optBoolean("core7Override", false),
                lastError = text("lastError"),
                customProfiles = custom, appRules = apps, activityRules = acts, appCategories = cats,
            )
        }
    }
}

object SchedulerPolicy {
    val MODE_ORDER = listOf("powersave", "balance", "performance", "fast")
    val HIDDEN_MODE_ORDER = listOf("pedestal")
    private val DISPLAY = mapOf("powersave" to "省电", "balance" to "均衡", "performance" to "性能", "fast" to "满血", "pedestal" to "底座")

    val DEFAULT_PROFILES: Map<String, ModeProfile> = linkedMapOf(
        "powersave" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(1400000, 1300000, 1400000),
            gpuMax = 36, ddrMin = 754000000,
            cpusetForeground = "0-5", cpusetTopApp = "0-5,7",
            core6Online = false, core7Online = true,
        ),
        "balance" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(1800000, 2100000, 2100000),
            gpuMax = 24, ddrMin = 754000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
        "performance" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(2100000, 2500000, 2700000),
            gpuMax = 8, ddrMin = 2067000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
        "fast" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(2200000, 2800000, 3100000),
            gpuMax = 6, ddrMin = 2067000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
    )

    val PEDESTAL_PROFILE: ModeProfile = ExtraProfiles.PEDESTAL_PROFILE
    val INACTIVE_PROFILE: ModeProfile = ExtraProfiles.INACTIVE_PROFILE
    val GAME_PROFILES: Map<String, ModeProfile> = ExtraProfiles.GAME_PROFILES
    val STARTUP_BOOST_PROFILE: ModeProfile = DEFAULT_PROFILES.getValue("performance")
    val STARTUP_WARMUP_PROFILE: ModeProfile = DEFAULT_PROFILES.getValue("balance")
    const val STARTUP_PRESSURE_LOAD_PCT = 70f
    const val STARTUP_ESCALATE_DELAY_MS = 1000L
    const val COLD_START_PROCESS_AGE_MS = 3000L
    private val LAUNCHER_PACKAGES = setOf("com.bbk.launcher2", "com.bbk.launcher", "com.android.launcher3")

    fun isColdStartProcess(ageMs: Long?): Boolean = ageMs != null && ageMs in 0 until COLD_START_PROCESS_AGE_MS

    fun isStartupGuardActive(config: ControlConfig, pkg: String?, changedAt: Long, now: Long): Boolean {
        if (!config.startupGuard || config.startupGuardMs <= 0L || pkg == null) return false
        if (pkg in LAUNCHER_PACKAGES || pkg.endsWith(".launcher")) return false
        val elapsed = now - changedAt
        return elapsed >= 0 && elapsed < config.startupGuardMs
    }

    fun startupGuardEligible(effectiveMode: String): Boolean = effectiveMode == "powersave" || effectiveMode == "balance"

    fun startupPressureHigh(loadPct: Float): Boolean = loadPct >= STARTUP_PRESSURE_LOAD_PCT

    fun startupCapHits(cpuCur: List<Long>, cpuMax: List<Long>): Int =
        cpuCur.indices.count { i ->
            val max = cpuMax.getOrNull(i) ?: 0L
            max > 0L && cpuCur[i] >= max * 98 / 100
        }

    fun startupBoostProfile(normal: ModeProfile, tier: Int): ModeProfile {
        val candidate = if (tier >= 2) STARTUP_BOOST_PROFILE else STARTUP_WARMUP_PROFILE
        return if (normal.cpuMax.sum() >= candidate.cpuMax.sum()) normal else candidate
    }

    fun withCoreOverrides(profile: ModeProfile, config: ControlConfig): ModeProfile = profile.copy(
        core6Online = config.core6Override ?: profile.core6Online,
        core7Online = config.core7Override ?: profile.core7Online,
    )

    val SCENE_CAMERA_PROFILE = ModeProfile(
        cpuMin = listOf(339000, 622000, 798000),
        cpuMax = listOf(2100000, 2500000, 2700000),
        gpuMax = 6, ddrMin = 2067000000,
        cpusetForeground = "0-7", cpusetTopApp = "0-7",
        core6Online = true, core7Online = true,
    )
    val SCENE_SHORTVIDEO_PROFILE = ModeProfile(
        cpuMin = listOf(339000, 622000, 798000),
        cpuMax = listOf(1300000, 1300000, 1300000),
        gpuMax = 38, ddrMin = 754000000,
        cpusetForeground = "0-3", cpusetTopApp = "0-5",
        core6Online = false, core7Online = false,
    )
    val SCENE_MUSIC_PROFILE = ModeProfile(
        cpuMin = listOf(339000, 622000, 798000),
        cpuMax = listOf(1300000, 1300000, 1300000),
        gpuMax = 38, ddrMin = 754000000,
        cpusetForeground = "0-3", cpusetTopApp = "0-3",
        core6Online = false, core7Online = false,
    )
    private val CAMERA_WHITELIST = setOf("com.android.camera", "com.vivo.gallery")

    fun sceneDisplayName(id: String): String = when (id) {
        "camera_boost" -> "相机/相册丝滑白名单"
        "shortvideo_saver" -> "短视频省电"
        "music_small_core" -> "音乐后台小核化"
        "game_boost" -> "游戏专项优化"
        "startup_boost" -> "冷启动保护"
        else -> id
    }

    /** 用户给分类添加的应用覆盖内置分类；没覆盖就用 BuiltinApps 原表。 */
    fun categoryFor(config: ControlConfig, packageName: String): String =
        config.appCategories[packageName]?.takeIf { it.isNotBlank() } ?: BuiltinApps.categoryFor(packageName)

    fun recommendedModeFor(config: ControlConfig, packageName: String): String? {
        val category = categoryFor(config, packageName)
        return if (category.isBlank()) null else BuiltinApps.recommendedModeForCategory(category)
    }

    fun categoryFor(state: DaemonState, packageName: String): String =
        state.appCategories[packageName]?.takeIf { it.isNotBlank() } ?: BuiltinApps.categoryFor(packageName)

    fun recommendedModeFor(state: DaemonState, packageName: String): String? {
        val category = categoryFor(state, packageName)
        return if (category.isBlank()) null else BuiltinApps.recommendedModeForCategory(category)
    }

    fun gameScopeFor(config: ControlConfig, packageName: String?): Boolean {
        if (packageName == null || !config.sceneGame) return false
        if (ExtraProfiles.isGamePackage(packageName)) return true
        val category = categoryFor(config, packageName)
        return category == "Game" || category == "GenshinImpact"
    }

    /** 场景优化只覆盖 “跟随全局”的省电/均衡，显式应用/Activity 规则与性能档不被压低。 */
    fun sceneProfileFor(config: ControlConfig, pkg: String?, activity: String?, effectiveMode: String): Pair<String, ModeProfile>? {
        if (pkg == null) return null
        if (activity != null && config.activityRules.containsKey(activity)) return null
        if (config.appRules.containsKey(pkg)) return null
        if (effectiveMode != "powersave" && effectiveMode != "balance") return null
        val category = categoryFor(config, pkg)
        if (config.sceneCamera && (pkg in CAMERA_WHITELIST || category == "Camera")) return "camera_boost" to SCENE_CAMERA_PROFILE
        if (config.sceneShortVideo && category == "ShortVideo") return "shortvideo_saver" to SCENE_SHORTVIDEO_PROFILE
        if (config.sceneMusic && category == "Music") return "music_small_core" to SCENE_MUSIC_PROFILE
        return null
    }

    fun displayName(id: String): String = DISPLAY[id] ?: id
    fun allProfiles(config: ControlConfig): Map<String, ModeProfile> = LinkedHashMap<String, ModeProfile>().apply {
        putAll(DEFAULT_PROFILES); put("pedestal", PEDESTAL_PROFILE); putAll(config.customProfiles)
    }
    fun exists(config: ControlConfig, id: String): Boolean =
        DEFAULT_PROFILES.containsKey(id) || id == "pedestal" || config.customProfiles.containsKey(id)
    fun isHiddenMode(id: String): Boolean = id in HIDDEN_MODE_ORDER

    fun validateProfile(p: ModeProfile): String? {
        if (p.cpuMin.size != 3 || p.cpuMax.size != 3) return "CPU 三簇必须各 3 个值"
        for (i in 0..2) {
            if (p.cpuMin[i] <= 0 || p.cpuMax[i] <= 0) return "CPU 频率必须大于 0"
            if (p.cpuMin[i] > p.cpuMax[i]) return "CPU${i} min 不能大于 max"
        }
        if (p.gpuMax < 0) return "GPU 上限不能为负"
        if (p.ddrMin <= 0) return "DDR 下限必须大于 0"
        val cpuset = Regex("^(all|[0-9]+(?:-[0-9]+)?(?:,[0-9]+(?:-[0-9]+)?)*)$")
        if (!cpuset.matches(p.cpusetForeground)) return "cpusetForeground 格式无效"
        if (!cpuset.matches(p.cpusetTopApp)) return "cpusetTopApp 格式无效"
        return null
    }

    fun validateCustomId(id: String): String? {
        if (!Regex("^[a-z0-9_-]{1,24}$").matches(id)) return "自定义档 id 只允许小写字母、数字、_、-（1-24 位）"
        if (DEFAULT_PROFILES.containsKey(id) || id == "pedestal") return "内置档位只读，不能覆盖"
        return null
    }

    fun resolveMode(config: ControlConfig, pkg: String?, activity: String?): String {
        if (activity != null && config.activityRules.containsKey(activity)) {
            val m = config.activityRules.getValue(activity)
            if (exists(config, m)) return m
        }
        if (pkg != null && config.appRules.containsKey(pkg)) {
            val m = config.appRules.getValue(pkg)
            if (exists(config, m)) return m
        }
        if (pkg != null && config.smartEnabled) {
            val m = recommendedModeFor(config, pkg)
            if (m != null && exists(config, m)) return m
        }
        return if (exists(config, config.activeMode)) config.activeMode else "balance"
    }

    /** 启动 seed 不再另存手写副本：与当前 activeMode 用同一张 profile 表生成。 */
    fun bootSeedProfile(config: ControlConfig): ModeProfile? =
        if (config.enabled) allProfiles(config)[config.activeMode] ?: DEFAULT_PROFILES.getValue("balance") else null
}
