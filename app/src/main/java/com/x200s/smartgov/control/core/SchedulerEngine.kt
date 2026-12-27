package com.x200s.smartgov.control.core

import org.json.JSONObject

class EngineException(val code: String, message: String) : Exception(message)

class SchedulerEngine(
    private val store: ConfigStore = ConfigStore(),
    private val sysfs: SysfsController = SysfsController(),
    private val resolver: ForegroundResolver = ForegroundResolver(),
) {
    private val lock = Any()
    private var config: ControlConfig = store.load()
    @Volatile private var state: DaemonState = DaemonState(activeMode = config.activeMode, effectiveMode = config.activeMode)
    private val startedAt = System.currentTimeMillis()
    private var lastForegroundPackage: String? = null
    private var foregroundChangedAt: Long = 0L
    private var startupTier: Int = 0
    private var knownProcesses: Map<String, ProcessIdentity>? = null

    fun tick(): DaemonState = synchronized(lock) {
        val now = System.currentTimeMillis()
        if (!config.enabled) {
            lastForegroundPackage = null
            foregroundChangedAt = 0L
            startupTier = 0
        }
        val fg = if (config.enabled) resolver.resolve() else null
        val fgPkg = fg?.packageName
        val processTable = if (config.enabled) sysfs.readProcessTable() else emptyMap()
        if (fgPkg == null) {
            lastForegroundPackage = null
            foregroundChangedAt = 0L
            startupTier = 0
        } else if (fgPkg != lastForegroundPackage) {
            val previous = knownProcesses?.get(fgPkg)
            val current = processTable[fgPkg]
            val cold = when {
                knownProcesses == null -> SchedulerPolicy.isColdStartProcess(sysfs.readProcessAgeMs(fgPkg))
                current == null -> false
                previous == null -> true
                else -> previous != current
            }
            lastForegroundPackage = fgPkg
            foregroundChangedAt = if (cold) now else 0L
            startupTier = if (cold) 1 else 0
        }
        knownProcesses = processTable
        val effective = if (config.enabled) SchedulerPolicy.resolveMode(config, fg?.packageName, fg?.key) else config.activeMode
        val scene = if (config.enabled) SchedulerPolicy.sceneProfileFor(config, fg?.packageName, fg?.key, effective) else null
        val screenOn = sysfs.readScreenOn()
        val gameScope = config.enabled && SchedulerPolicy.gameScopeFor(config, fg?.packageName)
        var startupGuardActive = config.enabled && screenOn && SchedulerPolicy.startupGuardEligible(effective) &&
            SchedulerPolicy.isStartupGuardActive(config, fgPkg, foregroundChangedAt, now) && startupTier > 0
        if (startupGuardActive) {
            if (now - foregroundChangedAt >= 200L && sysfs.isActivityFirstFrame(fgPkg ?: "")) {
                startupTier = 0
                foregroundChangedAt = 0L
                startupGuardActive = false
            } else if (startupTier < 2 && now - foregroundChangedAt >= SchedulerPolicy.STARTUP_ESCALATE_DELAY_MS) {
                val hits = SchedulerPolicy.startupCapHits(sysfs.readCpuCur(), sysfs.readCpuMax())
                if (SchedulerPolicy.startupPressureHigh(sysfs.readCpuLoadPct()) || hits >= 2) startupTier = 2
            }
        }
        var error: String? = null
        if (config.enabled) {
            val base = SchedulerPolicy.allProfiles(config)[effective] ?: SchedulerPolicy.DEFAULT_PROFILES.getValue("balance")
            val normal = when {
                !screenOn -> SchedulerPolicy.INACTIVE_PROFILE
                gameScope -> SchedulerPolicy.GAME_PROFILES[effective] ?: base
                scene != null -> scene.second
                else -> base
            }
            val profile = SchedulerPolicy.withCoreOverrides(
                if (startupGuardActive) SchedulerPolicy.startupBoostProfile(normal, startupTier) else normal,
                config,
            )
            error = sysfs.apply(profile)
        }
        val appliedScene = when {
            !screenOn -> ""
            startupGuardActive -> "startup_boost"
            gameScope -> "game_boost"
            else -> scene?.first ?: ""
        }
        val batteryStatus = sysfs.readBatteryStatus()
        val voltageUv = sysfs.readBatteryVoltageUv()
        val currentUa = sysfs.readBatteryCurrentUa()
        state = state.copy(
            seq = state.seq + 1,
            ts = now,
            enabled = config.enabled,
            smartEnabled = config.smartEnabled,
            sceneCamera = config.sceneCamera,
            sceneShortVideo = config.sceneShortVideo,
            sceneMusic = config.sceneMusic,
            sceneGame = config.sceneGame,
            sceneApplied = appliedScene,
            inactiveApplied = !screenOn,
            gameScope = gameScope,
            startupGuard = config.startupGuard,
            startupGuardMs = config.startupGuardMs,
            startupGuardActive = startupGuardActive,
            startupGuardTier = if (startupGuardActive) startupTier else 0,
            startupGuardRemainMs = if (startupGuardActive) (config.startupGuardMs - (now - foregroundChangedAt)).coerceAtLeast(0) else 0,
            activeMode = config.activeMode,
            effectiveMode = effective,
            foregroundPackage = fg?.packageName,
            foregroundActivity = fg?.activity,
            cpuCurKHz = sysfs.readCpuCur(),
            cpuMinKHz = sysfs.readCpuMin(),
            cpuMaxKHz = sysfs.readCpuMax(),
            gpuCur = sysfs.readGpuCur(),
            gpuFreqKHz = sysfs.readGpuFreqKHz(),
            gpuLoadPct = sysfs.readGpuLoadPct(),
            ddrCur = sysfs.readDdrCur(),
            batteryPct = sysfs.readBatteryPct(),
            batteryTempC = sysfs.readBatteryTempC(),
            batteryStatus = batteryStatus,
            batteryCurrentUa = currentUa,
            batteryVoltageUv = voltageUv,
            powerMw = SysfsController.computePowerMw(batteryStatus, voltageUv, currentUa),
            socTempMilliC = sysfs.readSocTempMilliC(),
            coreOnline = sysfs.readCoreOnline(),
            core6Override = config.core6Override,
            core7Override = config.core7Override,
            uptimeMs = now - startedAt,
            lastError = error,
            customProfiles = config.customProfiles,
            appRules = config.appRules,
            activityRules = config.activityRules,
            appCategories = config.appCategories,
        )
        store.saveState(state)
        store.appendPowerRecord(state)
        store.appendTimelineRecord(state)
        if (error != null) store.appendLog("tick: $error")
        state
    }

    fun handle(method: String, params: JSONObject): JSONObject = synchronized(lock) {
        when (method) {
            "ping" -> JSONObject().put("pong", true)
            "getState" -> state.toJson()
            "setEnabled" -> setEnabled(params.getBoolean("enabled"))
            "setMode" -> {
                val mode = params.optString("mode")
                if (!SchedulerPolicy.exists(config, mode)) throw EngineException("BAD_MODE", "未知档位: $mode")
                config = config.copy(activeMode = mode); store.save(config); tick().toJson()
            }
            "saveCustomProfile" -> saveCustomProfile(params)
            "deleteCustomProfile" -> deleteCustomProfile(params.optString("id"))
            "setAppRule" -> setAppRule(params)
            "clearAppRule" -> clearAppRule(params.optString("package"))
            "setActivityRule" -> setActivityRule(params)
            "clearActivityRule" -> clearActivityRule(params.optString("activity"))
            "setAppCategory" -> setAppCategory(params)
            "clearAppCategory" -> clearAppCategory(params.optString("package"))
            "resetBaseline" -> resetBaseline()
            "getLogs" -> JSONObject().put("log", store.readLogTail())
            "getPowerLog" -> JSONObject().put("powerLog", store.readPowerLogTail())
            "getPowerHistory" -> JSONObject()
                .put("powerHistoryCsv", store.readPowerLogSinceLastCharge())
                .put("timelineCsv", store.readTimelineLog())
            "setSmartEnabled" -> {
                config = config.copy(smartEnabled = params.optBoolean("enabled", true))
                store.save(config)
                tick().toJson()
            }
            "setStartupGuard" -> {
                config = config.copy(
                    startupGuard = params.optBoolean("enabled", config.startupGuard),
                    startupGuardMs = params.optLong("ms", config.startupGuardMs).coerceIn(0L, 60000L),
                )
                store.save(config)
                tick().toJson()
            }
            "setSceneOptimization" -> {
                val name = params.optString("name")
                val on = params.optBoolean("enabled", true)
                config = when (name) {
                    "camera" -> config.copy(sceneCamera = on)
                    "shortvideo" -> config.copy(sceneShortVideo = on)
                    "music" -> config.copy(sceneMusic = on)
                    "game" -> config.copy(sceneGame = on)
                    else -> throw EngineException("BAD_SCENE", "未知场景: $name")
                }
                store.save(config)
                tick().toJson()
            }
            "setCoreOnline" -> setCoreOnline(params)
            "clearCoreOverride" -> clearCoreOverride(params.optInt("core", -1))
            "reapply" -> tick().toJson()
            else -> throw EngineException("UNKNOWN_METHOD", "未知方法: $method")
        }
    }

    private fun setEnabled(value: Boolean): JSONObject {
        if (value && !config.enabled) {
            store.saveOriginal(sysfs.captureOriginal())
        }
        if (!value && config.enabled) {
            val orig = store.loadOriginal()
            if (orig != null) sysfs.restoreOriginal(orig)?.let { store.appendLog("restore: $it") }
        }
        config = config.copy(enabled = value)
        store.save(config)
        return tick().toJson()
    }

    private fun saveCustomProfile(params: JSONObject): JSONObject {
        val id = params.optString("id")
        SchedulerPolicy.validateCustomId(id)?.let { throw EngineException("BAD_PROFILE_ID", it) }
        val profile = try { ModeProfile.fromJson(params.getJSONObject("profile")) }
            catch (e: Exception) { throw EngineException("BAD_PROFILE", e.message ?: "profile 格式错误") }
        SchedulerPolicy.validateProfile(profile)?.let { throw EngineException("BAD_PROFILE", it) }
        config = config.copy(customProfiles = config.customProfiles + (id to profile))
        store.save(config)
        return tick().toJson()
    }

    private fun deleteCustomProfile(id: String): JSONObject {
        if (!config.customProfiles.containsKey(id)) throw EngineException("NO_SUCH_PROFILE", "没有自定义档: $id")
        val next = config.customProfiles.toMutableMap().also { it.remove(id) }
        config = config.copy(customProfiles = next, activeMode = if (config.activeMode == id) "balance" else config.activeMode)
        store.save(config)
        return tick().toJson()
    }

    private fun setAppRule(params: JSONObject): JSONObject {
        val pkg = params.optString("package").trim()
        val mode = params.optString("mode").trim()
        if (!Regex("^[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+$").matches(pkg)) throw EngineException("BAD_PACKAGE", "包名格式无效")
        if (!SchedulerPolicy.exists(config, mode)) throw EngineException("BAD_MODE", "未知档位: $mode")
        config = config.copy(appRules = config.appRules + (pkg to mode)); store.save(config); return tick().toJson()
    }

    private fun clearAppRule(pkg: String): JSONObject {
        config = config.copy(appRules = config.appRules - pkg); store.save(config); return tick().toJson()
    }

    private fun setAppCategory(params: JSONObject): JSONObject {
        val pkg = params.optString("package").trim()
        val category = params.optString("category").trim()
        if (!Regex("^[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+$").matches(pkg)) throw EngineException("BAD_PACKAGE", "包名格式无效")
        if (BuiltinApps.categoryInfos().none { it.category == category }) throw EngineException("BAD_CATEGORY", "未知分类: $category")
        config = config.copy(appCategories = config.appCategories + (pkg to category)); store.save(config); return tick().toJson()
    }

    private fun clearAppCategory(pkg: String): JSONObject {
        config = config.copy(appCategories = config.appCategories - pkg); store.save(config); return tick().toJson()
    }

    private fun setCoreOnline(params: JSONObject): JSONObject {
        val core = params.optInt("core", -1)
        if (core != 6 && core != 7) throw EngineException("BAD_CORE", "只能控制 CPU6 或 CPU7")
        if (!params.has("online")) throw EngineException("BAD_ONLINE", "缺少 online")
        val online = params.optBoolean("online", true)
        config = if (core == 6) config.copy(core6Override = online) else config.copy(core7Override = online)
        store.save(config)
        return tick().toJson()
    }

    private fun clearCoreOverride(core: Int): JSONObject {
        if (core != 6 && core != 7) throw EngineException("BAD_CORE", "只能控制 CPU6 或 CPU7")
        config = if (core == 6) config.copy(core6Override = null) else config.copy(core7Override = null)
        store.save(config)
        return tick().toJson()
    }

    private fun setActivityRule(params: JSONObject): JSONObject {
        val activity = params.optString("activity").trim()
        val mode = params.optString("mode").trim()
        if (!activity.contains("/") || activity.isBlank()) throw EngineException("BAD_ACTIVITY", "Activity 需为 包名/.Activity")
        if (!SchedulerPolicy.exists(config, mode)) throw EngineException("BAD_MODE", "未知档位: $mode")
        config = config.copy(activityRules = config.activityRules + (activity to mode)); store.save(config); return tick().toJson()
    }

    private fun clearActivityRule(activity: String): JSONObject {
        config = config.copy(activityRules = config.activityRules - activity); store.save(config); return tick().toJson()
    }

    private fun resetBaseline(): JSONObject {
        config = config.copy(customProfiles = emptyMap(), activeMode = "balance", appRules = emptyMap(), activityRules = emptyMap(), appCategories = emptyMap(), smartEnabled = true,
            sceneCamera = true, sceneShortVideo = true, sceneMusic = true, sceneGame = true, startupGuard = true, startupGuardMs = 5000L,
            core6Override = null, core7Override = null)
        store.save(config)
        return tick().toJson()
    }
}
