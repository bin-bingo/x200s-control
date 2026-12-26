package com.x200s.smartgov.control.core

import java.util.concurrent.TimeUnit

data class ForegroundInfo(val packageName: String, val activity: String) {
    /** Canonical activity rule key, e.g. com.foo/.MainActivity */
    val key: String get() = "$packageName/$activity"
}

class ForegroundResolver(private val clock: () -> Long = System::currentTimeMillis) {
    private var cached: ForegroundInfo? = null
    private var cachedAt = 0L

    fun resolve(): ForegroundInfo? {
        val now = clock()
        if (cachedAt != 0L && now - cachedAt < 450L) return cached
        cached = runDumpsys()
        cachedAt = now
        return cached
    }

    private fun runDumpsys(): ForegroundInfo? = try {
        val p = ProcessBuilder("/system/bin/sh", "-c", "dumpsys activity activities 2>/dev/null")
            .redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor(1, TimeUnit.SECONDS)
        parse(out)
    } catch (_: Exception) { null }

    companion object {
        private const val SELF_PACKAGE = "com.x200s.smartgov.control"
        private val LINE = Regex("(?:topResumedActivity|mResumedActivity)[^\\n]*?([A-Za-z0-9_.]+)/([^\\s}]+)")

        fun parse(output: String, selfPackage: String = SELF_PACKAGE): ForegroundInfo? {
            // Vivo's floating-window task keeps "topResumedActivity" even after
            // the user switches apps behind it, so prefer a non-self task when
            // one exists. With no other task, the scheduler app itself is foreground.
            var selfInfo: ForegroundInfo? = null
            for (match in LINE.findAll(output)) {
                val pkg = match.groupValues[1]
                val raw = match.groupValues[2].trim()
                if (pkg.isBlank() || raw.isBlank()) continue
                val activity = when {
                    raw.startsWith(".") -> raw
                    raw.startsWith("$pkg.") -> "." + raw.removePrefix("$pkg.")
                    raw.startsWith(pkg + "/") -> raw.removePrefix(pkg + "/")
                    else -> raw
                }
                if (pkg == selfPackage) {
                    if (selfInfo == null) selfInfo = ForegroundInfo(pkg, activity)
                    continue
                }
                return ForegroundInfo(pkg, activity)
            }
            return selfInfo
        }
    }
}
