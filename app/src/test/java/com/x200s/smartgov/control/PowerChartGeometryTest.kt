package com.x200s.smartgov.control

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerChartGeometryTest {
    @Test fun zeroSitsAtBottomAndHigherConsumptionGoesUp() {
        val maxMw = 2000f
        val zero = dischargeHeightFraction(0f, maxMw)
        val light = dischargeHeightFraction(600f, maxMw)
        val heavy = dischargeHeightFraction(1800f, maxMw)
        assertEquals(0f, zero, 0.0001f)
        assertTrue(light > zero)
        assertTrue(heavy > light)
        assertTrue(1f - heavy < 1f - light)
    }

    @Test fun chargingPointsDoNotStealScaleFromDischarge() {
        val hist = listOf(
            HistoryPoint(ts = 1, batteryPct = 50, cpuAvgKHz = 0, powerMw = 5000),
            HistoryPoint(ts = 2, batteryPct = 49, cpuAvgKHz = 0, powerMw = -800),
            HistoryPoint(ts = 3, batteryPct = 49, cpuAvgKHz = 0, powerMw = -1200),
        )
        assertEquals(1500f, dischargeAxisMaxMw(hist), 0f)
    }

    @Test fun axisKeepsMinimumRangeAndClampsAboveMax() {
        assertEquals(500f, dischargeAxisMaxMw(listOf(HistoryPoint(1, 50, 0, powerMw = -100))), 0f)
        assertEquals(0.96f, dischargeHeightFraction(9999f, 1000f), 0.0001f)
    }
}
