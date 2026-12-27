package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupGuardTest {
    @Test fun startupBoostUsesPerformanceProfile() {
        assertEquals(SchedulerPolicy.DEFAULT_PROFILES.getValue("performance"), SchedulerPolicy.STARTUP_BOOST_PROFILE)
        assertEquals(listOf(2100000L, 2500000L, 2700000L), SchedulerPolicy.STARTUP_BOOST_PROFILE.cpuMax)
        assertEquals(8, SchedulerPolicy.STARTUP_BOOST_PROFILE.gpuMax)
    }

    @Test fun startupGuardOnlyAppliesToFreshNonLauncherForeground() {
        val c = ControlConfig(startupGuard = true, startupGuardMs = 5000L)
        assertTrue(SchedulerPolicy.isStartupGuardActive(c, "com.foo", 1000L, 1000L))
        assertTrue(SchedulerPolicy.isStartupGuardActive(c, "com.foo", 1000L, 5999L))
        assertFalse(SchedulerPolicy.isStartupGuardActive(c, "com.foo", 1000L, 6000L))
        assertFalse(SchedulerPolicy.isStartupGuardActive(c, "com.foo", 1000L, 999L))
        assertFalse(SchedulerPolicy.isStartupGuardActive(c, "com.bbk.launcher2", 1000L, 1000L))
        assertFalse(SchedulerPolicy.isStartupGuardActive(c, null, 1000L, 1000L))
        assertFalse(SchedulerPolicy.isStartupGuardActive(c.copy(startupGuard = false), "com.foo", 1000L, 1000L))
        assertFalse(SchedulerPolicy.isStartupGuardActive(c.copy(startupGuardMs = 0L), "com.foo", 1000L, 1000L))
    }

    @Test fun startupFieldsRoundTripThroughConfigAndState() {
        val c = ControlConfig.fromJson(ControlConfig(startupGuard = true, startupGuardMs = 5000L).toJson())
        assertTrue(c.startupGuard)
        assertEquals(5000L, c.startupGuardMs)

        val s = DaemonState(startupGuard = true, startupGuardMs = 5000L, startupGuardActive = true, startupGuardRemainMs = 4321L)
        val got = DaemonState.fromJson(s.toJson())
        assertTrue(got.startupGuard)
        assertEquals(5000L, got.startupGuardMs)
        assertTrue(got.startupGuardActive)
        assertEquals(4321L, got.startupGuardRemainMs)
    }

    @Test fun coldStartRequiresYoungProcess() {
        assertTrue(SchedulerPolicy.isColdStartProcess(0L))
        assertTrue(SchedulerPolicy.isColdStartProcess(2999L))
        assertFalse(SchedulerPolicy.isColdStartProcess(3000L))
        assertFalse(SchedulerPolicy.isColdStartProcess(null))
        assertFalse(SchedulerPolicy.isColdStartProcess(-1L))
    }

    @Test fun procStatStartTimeDecodesProcessAge() {
        val after = (0 until 20).joinToString(" ") { if (it == 19) "100" else "0" }
        assertEquals(14000L, SysfsController.parseProcessAgeMs("1234 (com.foo) $after", 15.0))
        assertEquals(null, SysfsController.parseProcessAgeMs("garbage", 15.0))
    }

    @Test fun startupTierOneWarmupNeverDowngrades() {
        assertEquals(SchedulerPolicy.DEFAULT_PROFILES.getValue("balance"), SchedulerPolicy.STARTUP_WARMUP_PROFILE)
        assertEquals(SchedulerPolicy.DEFAULT_PROFILES.getValue("balance"), SchedulerPolicy.startupBoostProfile(SchedulerPolicy.DEFAULT_PROFILES.getValue("powersave"), 1))
        assertEquals(SchedulerPolicy.DEFAULT_PROFILES.getValue("performance"), SchedulerPolicy.startupBoostProfile(SchedulerPolicy.DEFAULT_PROFILES.getValue("powersave"), 2))
        assertEquals(SchedulerPolicy.SCENE_CAMERA_PROFILE, SchedulerPolicy.startupBoostProfile(SchedulerPolicy.SCENE_CAMERA_PROFILE, 1))
        assertEquals(SchedulerPolicy.DEFAULT_PROFILES.getValue("fast"), SchedulerPolicy.startupBoostProfile(SchedulerPolicy.DEFAULT_PROFILES.getValue("fast"), 2))
    }

    @Test fun startupPressureSignalsNeedLoadOrTwoCapHits() {
        assertFalse(SchedulerPolicy.startupPressureHigh(69.9f))
        assertTrue(SchedulerPolicy.startupPressureHigh(70f))
        assertEquals(2, SchedulerPolicy.startupCapHits(listOf(1000000L, 980000L, 0L), listOf(1000000L, 1000000L, 1000000L)))
        assertEquals(0, SchedulerPolicy.startupCapHits(listOf(500000L, 0L, 0L), listOf(1000000L, 1000000L, 1000000L)))
        assertTrue(SchedulerPolicy.startupGuardEligible("powersave"))
        assertTrue(SchedulerPolicy.startupGuardEligible("balance"))
        assertFalse(SchedulerPolicy.startupGuardEligible("performance"))
        assertFalse(SchedulerPolicy.startupGuardEligible("fast"))
    }

    @Test fun activityFirstFrameParserRequiresTopResumeBlockDrawnVisible() {
        val dump = """
            topResumedActivity=ActivityRecord{1 u0 com.foo/.MainActivity t1 d0}
              mVisibleRequested=true reportedDrawn=true
              mNumDrawnWindows=1 allDrawn=true)
              nowVisible=true lastVisibleTime=-1s
            ActivityRecord{2 u0 com.bar/.MainActivity t1 d0} allDrawn=true nowVisible=true
        """.trimIndent()
        assertTrue(SysfsController.parseActivityFirstFrame(dump, "com.foo"))
        assertFalse(SysfsController.parseActivityFirstFrame(dump.replace("allDrawn=true", "allDrawn=false"), "com.foo"))
        assertFalse(SysfsController.parseActivityFirstFrame(dump, "com.baz"))
    }

    @Test fun processIdentityDistinguishesNewPidOrStartTime() {
        assertEquals(ProcessIdentity(123, 100L), ProcessIdentity(123, 100L))
        assertFalse(ProcessIdentity(123, 100L) == ProcessIdentity(124, 100L))
        assertFalse(ProcessIdentity(123, 100L) == ProcessIdentity(123, 101L))
    }

    @Test fun startupGuardTierRoundTrips() {
        val s = DaemonState(startupGuardActive = true, startupGuardTier = 2)
        assertEquals(2, DaemonState.fromJson(s.toJson()).startupGuardTier)
    }
}
