package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V29ExtraPoliciesTest {
    @Test fun gamePackagesCoverOriginalGamesList() {
        assertEquals(24, ExtraProfiles.GAME_PACKAGES.size)
        assertTrue(ExtraProfiles.isGamePackage("com.tencent.tmgp.sgame"))
        assertTrue(ExtraProfiles.isGamePackage("xyz.aethersx2.android"))
        assertFalse(ExtraProfiles.isGamePackage("com.ss.android.ugc.aweme"))
    }

    @Test fun gameProfilesUseCorrectedCeilingsAndLowestMins() {
        val lowest = listOf(339000L, 622000L, 798000L)
        for ((id, p) in SchedulerPolicy.GAME_PROFILES) {
            assertEquals("$id game min", lowest, p.cpuMin)
            assertEquals("$id game gpu", 5, p.gpuMax)
        }
        assertEquals(listOf(1800000L, 2100000L, 2300000L), SchedulerPolicy.GAME_PROFILES.getValue("balance").cpuMax)
        assertEquals(listOf(2100000L, 2500000L, 2700000L), SchedulerPolicy.GAME_PROFILES.getValue("performance").cpuMax)
        assertEquals(listOf(2200000L, 2800000L, 3100000L), SchedulerPolicy.GAME_PROFILES.getValue("fast").cpuMax)
        assertEquals(listOf(2400000L, 3200000L, 3400000L), SchedulerPolicy.GAME_PROFILES.getValue("pedestal").cpuMax)
    }

    @Test fun pedestalIsHiddenButAvailableAsCompatMode() {
        val c = ControlConfig()
        assertTrue(SchedulerPolicy.exists(c, "pedestal"))
        assertFalse(SchedulerPolicy.MODE_ORDER.contains("pedestal"))
        assertEquals("底座", SchedulerPolicy.displayName("pedestal"))
        assertEquals(listOf(2400000L, 3000000L, 3200000L), SchedulerPolicy.PEDESTAL_PROFILE.cpuMax)
        assertEquals(6, SchedulerPolicy.PEDESTAL_PROFILE.gpuMax)
        assertNotNull(SchedulerPolicy.allProfiles(c)["pedestal"])
    }

    @Test fun inactiveProfileAndBootSeedComeFromSameTables() {
        assertEquals(listOf(1100000L, 1100000L, 1000000L), SchedulerPolicy.INACTIVE_PROFILE.cpuMax)
        assertEquals(42, SchedulerPolicy.INACTIVE_PROFILE.gpuMax)
        assertEquals(SchedulerPolicy.DEFAULT_PROFILES.getValue("performance"),
            SchedulerPolicy.bootSeedProfile(ControlConfig(enabled = true, activeMode = "performance")))
    }

    @Test fun daemonStateRoundTripsV29Flags() {
        val s = DaemonState(inactiveApplied = true, gameScope = true)
        val back = DaemonState.fromJson(s.toJson())
        assertTrue(back.inactiveApplied)
        assertTrue(back.gameScope)
    }
}
