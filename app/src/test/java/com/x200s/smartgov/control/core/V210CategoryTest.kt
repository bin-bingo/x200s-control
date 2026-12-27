package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V210CategoryTest {
    @Test fun appCategoriesOverrideBuiltinClassification() {
        val c = ControlConfig(appCategories = mapOf("com.example.reader" to "Music"))
        assertEquals("Music", SchedulerPolicy.categoryFor(c, "com.example.reader"))
        assertEquals("powersave", SchedulerPolicy.recommendedModeFor(c, "com.example.reader"))
        assertNull(SchedulerPolicy.recommendedModeFor(ControlConfig(), "com.example.reader"))
    }

    @Test fun customGameCategoryUsesGameOptimization() {
        val c = ControlConfig(appCategories = mapOf("com.example.racing" to "Game"))
        assertTrue(SchedulerPolicy.gameScopeFor(c, "com.example.racing"))
        assertEquals("performance", SchedulerPolicy.recommendedModeFor(c, "com.example.racing"))
        assertFalse(SchedulerPolicy.gameScopeFor(c.copy(sceneGame = false), "com.example.racing"))
        assertFalse(SchedulerPolicy.gameScopeFor(c, "com.example.none"))
    }

    @Test fun sceneGameSwitchAndCategoriesRoundTrip() {
        val c = ControlConfig(sceneGame = false, appCategories = mapOf("com.example.reader" to "Reader"))
        val r = ControlConfig.fromJson(c.toJson())
        assertFalse(r.sceneGame)
        assertEquals("Reader", r.appCategories["com.example.reader"])
        val s = DaemonState(sceneGame = false, appCategories = c.appCategories)
        val b = DaemonState.fromJson(s.toJson())
        assertFalse(b.sceneGame)
        assertEquals("Reader", b.appCategories["com.example.reader"])
        assertEquals("powersave", SchedulerPolicy.recommendedModeFor(s, "com.example.reader"))
    }
}
