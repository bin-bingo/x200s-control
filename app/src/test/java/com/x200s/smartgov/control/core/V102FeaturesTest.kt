package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V102FeaturesTest {
    @Test fun otaManifestParsesFlatAndChannelForms() {
        val flat = """{"versionCode":102,"versionName":"1.0.2","apkUrl":"https://example.com/a.apk","sha256":"ABCD","sizeBytes":123,"notes":"fix"}"""
        val a = OtaClient.parseManifest(flat, OtaClient.CHANNEL_STABLE)
        assertEquals(102, a.versionCode)
        assertEquals("1.0.2", a.versionName)
        assertEquals("abcd", a.sha256)
        assertEquals(123L, a.sizeBytes)
        assertTrue(OtaClient.isNewer(101, a))
        assertFalse(OtaClient.isNewer(102, a))
        val channels = """{"channels":{"beta":{"versionCode":103,"versionName":"1.0.3","apkUrl":"https://example.com/b.apk"}}}"""
        assertEquals(103, OtaClient.parseManifest(channels, OtaClient.CHANNEL_BETA).versionCode)
    }

    @Test fun otaManifestRejectsMissingVersion() {
        var failed = false
        try { OtaClient.parseManifest("""{"versionCode":0}""", OtaClient.CHANNEL_STABLE) } catch (e: Exception) { failed = true }
        assertTrue(failed)
    }

    @Test fun coreOverridesRoundTripThroughConfigAndState() {
        val c = ControlConfig(core6Override = false, core7Override = true)
        val back = ControlConfig.fromJson(c.toJson())
        assertEquals(false, back.core6Override)
        assertEquals(true, back.core7Override)
        val s = DaemonState.fromJson(DaemonState(core6Override = false).toJson())
        assertEquals(false, s.core6Override)
        assertNull(s.core7Override)
    }

    @Test fun withCoreOverridesChangesOnlyOnlineFlags() {
        val base = SchedulerPolicy.DEFAULT_PROFILES.getValue("balance")
        val changed = SchedulerPolicy.withCoreOverrides(base, ControlConfig(core6Override = false, core7Override = false))
        assertFalse(changed.core6Online)
        assertFalse(changed.core7Online)
        assertEquals(base.cpuMax, changed.cpuMax)
        assertEquals(base.gpuMax, changed.gpuMax)
        assertEquals(base.core6Online, SchedulerPolicy.withCoreOverrides(base, ControlConfig()).core6Online)
    }
}
