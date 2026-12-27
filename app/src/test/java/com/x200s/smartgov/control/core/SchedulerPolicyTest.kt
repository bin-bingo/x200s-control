package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedulerPolicyTest {
    @Test fun defaultProfilesMatchBaseline() {
        val p = SchedulerPolicy.DEFAULT_PROFILES.getValue("powersave")
        assertEquals(listOf(339000L, 622000L, 798000L), p.cpuMin)
        assertEquals(listOf(1400000L, 1300000L, 1400000L), p.cpuMax)
        assertEquals(36, p.gpuMax)
        assertEquals(754000000L, p.ddrMin)
        assertEquals("0-5", p.cpusetForeground)
        assertEquals("0-5,7", p.cpusetTopApp)
        assertEquals(false, p.core6Online)

        val f = SchedulerPolicy.DEFAULT_PROFILES.getValue("fast")
        assertEquals(listOf(2200000L, 2800000L, 3100000L), f.cpuMax)
        assertEquals(6, f.gpuMax)
    }

    @Test fun v28UnifiesCpuMinFloorsWithoutTouchingCeilings() {
        val lowest = listOf(339000L, 622000L, 798000L)
        for (id in SchedulerPolicy.MODE_ORDER) {
            assertEquals("$id min", lowest, SchedulerPolicy.DEFAULT_PROFILES.getValue(id).cpuMin)
        }
        assertEquals(lowest, SchedulerPolicy.SCENE_CAMERA_PROFILE.cpuMin)
        assertEquals(listOf(2100000L, 2500000L, 2700000L), SchedulerPolicy.DEFAULT_PROFILES.getValue("performance").cpuMax)
        assertEquals(listOf(2200000L, 2800000L, 3100000L), SchedulerPolicy.DEFAULT_PROFILES.getValue("fast").cpuMax)
    }

    @Test fun resolveModePrefersActivityThenPackageThenGlobal() {
        val c = ControlConfig(activeMode = "balance", appRules = mapOf("com.foo" to "performance"), activityRules = mapOf("com.foo/.MainActivity" to "fast"))
        assertEquals("fast", SchedulerPolicy.resolveMode(c, "com.foo", "com.foo/.MainActivity"))
        assertEquals("performance", SchedulerPolicy.resolveMode(c, "com.foo", "com.foo/.Other"))
        assertEquals("balance", SchedulerPolicy.resolveMode(c, "com.bar", null))
    }

    @Test fun sceneProfilesFollowOriginalCategoriesAndYieldToExplicitRules() {
        val c = ControlConfig(activeMode = "balance")
        val cam = SchedulerPolicy.sceneProfileFor(c, "com.android.camera", null, "balance")
        assertEquals("camera_boost", cam?.first)
        assertEquals(listOf(2100000L, 2500000L, 2700000L), cam?.second?.cpuMax)
        assertEquals("shortvideo_saver", SchedulerPolicy.sceneProfileFor(c, "com.ss.android.ugc.aweme", null, "balance")?.first)
        assertEquals(1300000L, SchedulerPolicy.sceneProfileFor(c, "com.ss.android.ugc.aweme", null, "balance")?.second?.cpuMax?.get(0))
        assertEquals("music_small_core", SchedulerPolicy.sceneProfileFor(c, "com.tencent.qqmusic", null, "balance")?.first)
        assertNull(SchedulerPolicy.sceneProfileFor(c.copy(appRules = mapOf("com.ss.android.ugc.aweme" to "performance")), "com.ss.android.ugc.aweme", null, "balance"))
        assertNull(SchedulerPolicy.sceneProfileFor(c.copy(sceneShortVideo = false), "com.ss.android.ugc.aweme", null, "balance"))
        assertNull(SchedulerPolicy.sceneProfileFor(c, "com.ss.android.ugc.aweme", null, "performance"))
        assertNull(SchedulerPolicy.sceneProfileFor(c, null, null, "balance"))
    }

    @Test fun validationRejectsBadProfiles() {
        val good = SchedulerPolicy.DEFAULT_PROFILES.getValue("balance")
        assertNull(SchedulerPolicy.validateProfile(good))
        assertNotNull(SchedulerPolicy.validateProfile(good.copy(cpuMin = listOf(3000000, 1, 1))))
        assertNotNull(SchedulerPolicy.validateProfile(good.copy(cpusetForeground = "bad")))
        assertNotNull(SchedulerPolicy.validateCustomId("balance"))
        assertNull(SchedulerPolicy.validateCustomId("my-game"))
    }

    @Test fun foregroundParserReadsResumedActivity() {
        val out = "  topResumedActivity=ActivityRecord{1a2b u0 com.example.game/.MainActivity t12}\n"
        val fg = ForegroundResolver.parse(out)
        assertNotNull(fg)
        assertEquals("com.example.game", fg!!.packageName)
        assertEquals("com.example.game/.MainActivity", fg.key)
    }
}
