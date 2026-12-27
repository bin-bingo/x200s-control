package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class TimelineHistoryTest {
    @Test fun parsesTimelineCsv() {
        val csv = TimelineHistory.HEADER + "\n100,powersave,com.ss.android.ugc.aweme\n200,balance,com.foo,bar\n"
        val got = TimelineHistory.parse(csv)
        assertEquals(2, got.size)
        assertEquals(TimelinePoint(100, "powersave", "com.ss.android.ugc.aweme"), got[0])
        assertEquals("balance", got[1].mode)
        assertEquals("com.foo,bar", got[1].foreground)
    }

    @Test fun timelineRecordKeepsChargingSamples() {
        val dir = Files.createTempDirectory("x200s-timeline").toFile()
        val store = ConfigStore(java.io.File(dir, "ctl"))
        val first = DaemonState(ts = 100, batteryStatus = "Charging", effectiveMode = "powersave", foregroundPackage = "com.foo")
        val second = DaemonState(ts = 101, batteryStatus = "Charging", effectiveMode = "performance", foregroundPackage = "com.bar")
        store.appendTimelineRecord(first)
        store.appendTimelineRecord(second)
        val text = store.readTimelineLog(10)
        assertTrue(text.startsWith(TimelineHistory.HEADER))
        assertTrue(text.contains("100,powersave,com.foo"))
        assertTrue(text.contains("101,performance,com.bar"))
    }
}
