package com.x200s.smartgov.control.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class EngineTest {
    @Test fun configStoreRoundTrip() {
        val dir = Files.createTempDirectory("x200s-config").toFile()
        val store = ConfigStore(dir)
        val c = ControlConfig(enabled = true, activeMode = "performance", appRules = mapOf("com.foo" to "fast"))
        assertTrue(store.save(c))
        val got = store.load()
        assertEquals("performance", got.activeMode)
        assertEquals("fast", got.appRules["com.foo"])
        assertTrue(got.enabled)
    }

    @Test fun setEnabledWritesBaselineValuesToNodes() {
        val dir = Files.createTempDirectory("x200s-sysfs").toFile()
        val store = ConfigStore(java.io.File(dir, "ctl"))
        val sysfs = SysfsController(dir.absolutePath)
        val engine = SchedulerEngine(store, sysfs, ForegroundResolver { 0L })

        engine.handle("setEnabled", JSONObject().put("enabled", true))
        val p0min = java.io.File(dir, "sys/devices/system/cpu/cpufreq/policy0/scaling_min_freq").readText()
        val top = java.io.File(dir, "dev/cpuset/top-app/cpus").readText()
        assertEquals("339000", p0min)
        assertEquals("0-7", top)
        val state = engine.handle("getState", JSONObject())
        assertTrue(state.optBoolean("enabled"))

        engine.handle("setMode", JSONObject().put("mode", "fast"))
        assertEquals("2200000", java.io.File(dir, "sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq").readText())
    }

    @Test fun dispatcherReturnsStructuredError() {
        val dir = Files.createTempDirectory("x200s-disp").toFile()
        val engine = SchedulerEngine(ConfigStore(java.io.File(dir, "ctl")), SysfsController(dir.absolutePath), ForegroundResolver { 0L })
        val out = ProtocolDispatcher(engine).dispatch("{\"id\":7,\"method\":\"setMode\",\"params\":{\"mode\":\"nope\"}}")
        val o = JSONObject(out)
        assertEquals(false, o.optBoolean("ok"))
        assertEquals("BAD_MODE", o.getJSONObject("error").getString("code"))
    }

    @Test fun daemonStateRoundTripsNewTelemetry() {
        val s = DaemonState(seq = 9, batteryTempC = 27.5f, batteryStatus = "Charging", batteryCurrentUa = 487000, coreOnline = listOf(true, true, false, true, true, true, true, true), gpuFreqKHz = 169000, gpuLoadPct = 37, batteryVoltageUv = 3900000, powerMw = 5008, socTempMilliC = 36094)
        val got = DaemonState.fromJson(s.toJson())
        assertEquals(27.5f, got.batteryTempC, 0.01f)
        assertEquals("Charging", got.batteryStatus)
        assertEquals(487000L, got.batteryCurrentUa)
        assertEquals(listOf(true, true, false, true, true, true, true, true), got.coreOnline)
        assertEquals(169000L, got.gpuFreqKHz)
        assertEquals(37, got.gpuLoadPct)
        assertEquals(3900000L, got.batteryVoltageUv)
        assertEquals(5008L, got.powerMw)
        assertEquals(36094L, got.socTempMilliC)
    }

    @Test fun powerCalculationAndRecordFollowV24Convention() {
        assertEquals(5008L, SysfsController.computePowerMw("Charging", 3900000, -1284000))
        assertEquals(-5008L, SysfsController.computePowerMw("Discharging", 3900000, 1284000))
        assertEquals(0L, SysfsController.computePowerMw("Full", 3900000, 1284000))
        val dir = Files.createTempDirectory("x200s-power").toFile()
        val store = ConfigStore(java.io.File(dir, "ctl"))
        val s = DaemonState(ts = 123, batteryStatus = "Charging", batteryPct = 32, batteryVoltageUv = 3900000, batteryCurrentUa = -1284000, powerMw = 5008, batteryTempC = 26f, socTempMilliC = 36094, ddrCur = 754000000, gpuCur = 24, effectiveMode = "balance", foregroundPackage = "com.foo")
        store.appendPowerRecord(s)
        val text = store.readPowerLogTail(10)
        assertTrue(text.startsWith(POWER_LOG_HEADER))
        assertTrue(text.contains(",5008,26000,36094,754000000,24,balance,com.foo"))
    }

    @Test fun getLogsReturnsTailAndResetBaselineClearsRules() {
        val dir = Files.createTempDirectory("x200s-logs").toFile()
        val store = ConfigStore(java.io.File(dir, "ctl"))
        store.appendLog("hello log")
        val engine = SchedulerEngine(store, SysfsController(dir.absolutePath), ForegroundResolver { 0L })
        engine.handle("setAppRule", JSONObject().put("package", "com.foo").put("mode", "fast"))
        assertTrue(engine.handle("getLogs", JSONObject()).getString("log").contains("hello log"))
        engine.handle("resetBaseline", JSONObject())
        assertEquals(0, engine.handle("getState", JSONObject()).getJSONObject("appRules").length())
    }
}
