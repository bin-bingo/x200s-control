package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PowerHistoryTest {
    private fun row(epoch: Long, status: String, power: Long = 1000) = PowerPoint(
        epochMs = epoch, status = status, capacity = 50, voltageUv = 3_900_000, currentUa = 1000,
        powerMw = power, batteryMilliC = 26000, socMilliC = 36000, ddrHz = 754000000,
        gpuIndex = 24, mode = "balance", foreground = "com.foo",
    )

    @Test fun lastChargeEndUsesLastChargingToNotChargingBoundary() {
        val rows = listOf(row(100, "Charging"), row(200, "Charging"), row(300, "Discharging"), row(400, "Charging"), row(500, "Discharging"))
        assertEquals(4, PowerHistory.lastChargeEndIndex(rows))
        assertEquals(500L, PowerHistory.lastChargeEndTs(rows))
        assertEquals(listOf(500L), PowerHistory.sinceLastChargeEnd(rows).map { it.epochMs })
        assertNull(PowerHistory.lastChargeEndTs(listOf(row(1, "Charging"), row(2, "Charging"))))
        assertEquals(0, PowerHistory.lastChargeEndIndex(listOf(row(1, "Charging"), row(2, "Charging"))))
    }

    @Test fun sinceLastChargeEndDropsChargingSamples() {
        val rows = listOf(row(100, "Charging"), row(200, "Discharging"), row(300, "Charging"), row(400, "Discharging"), row(500, "Charging"))
        assertEquals(3, PowerHistory.lastChargeEndIndex(rows))
        assertEquals(listOf(400L), PowerHistory.sinceLastChargeEnd(rows).map { it.epochMs })
    }

    @Test fun csvRoundTripKeepsAllColumns() {
        val p = row(99, "Charging", 5008)
        val parsed = PowerHistory.parse(POWER_LOG_HEADER + "\n" + p.toCsv()).single()
        assertEquals(p, parsed)
    }

    @Test fun averageAndPeakUseAbsolutePower() {
        val rows = listOf(row(1, "Charging", 4000), row(2, "Discharging", -2000), row(3, "Discharging", 0))
        assertEquals(2000L, PowerHistory.averagePowerMw(rows))
        assertEquals(4000L, PowerHistory.peakPowerMw(rows))
    }

    @Test fun builtinCategoriesMatchOriginalRecommendationTable() {
        assertEquals("powersave", BuiltinApps.recommendedModeFor("com.ss.android.ugc.aweme"))
        assertEquals("powersave", BuiltinApps.recommendedModeFor("com.dragon.read"))
        assertEquals("performance", BuiltinApps.recommendedModeFor("com.antutu.ABenchMark"))
        assertNull(BuiltinApps.recommendedModeFor("com.example.unknown"))
        assertEquals(16, BuiltinApps.categoryInfos().size)
    }

    @Test fun smartRecommendationSitsBelowExplicitRuleAndCanBeDisabled() {
        val c = ControlConfig(activeMode = "balance", smartEnabled = true)
        assertEquals("powersave", SchedulerPolicy.resolveMode(c, "com.ss.android.ugc.aweme", null))
        val explicit = c.copy(appRules = mapOf("com.ss.android.ugc.aweme" to "fast"))
        assertEquals("fast", SchedulerPolicy.resolveMode(explicit, "com.ss.android.ugc.aweme", null))
        assertEquals("balance", SchedulerPolicy.resolveMode(c.copy(smartEnabled = false), "com.ss.android.ugc.aweme", null))
    }
}
