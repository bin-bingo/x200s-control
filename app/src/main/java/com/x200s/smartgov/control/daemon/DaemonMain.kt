package com.x200s.smartgov.control.daemon

import com.x200s.smartgov.control.core.ConfigStore
import com.x200s.smartgov.control.core.DaemonServer
import com.x200s.smartgov.control.core.SchedulerEngine

object DaemonMain {
    @JvmStatic
    fun main(args: Array<String>) {
        val store = ConfigStore()
        store.ensureDir()
        try { store.pidFile.writeText(android.os.Process.myPid().toString()) } catch (_: Exception) { }
        val engine = SchedulerEngine(store)
        try {
            DaemonServer(engine).run()
        } catch (e: Exception) {
            store.appendLog("daemon exit: ${e.message}")
        } finally {
            try { store.pidFile.delete() } catch (_: Exception) { }
        }
    }
}
