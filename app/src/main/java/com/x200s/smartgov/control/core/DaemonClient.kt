package com.x200s.smartgov.control.core

import android.net.LocalSocket
import android.net.LocalSocketAddress
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.atomic.AtomicLong

object DaemonClient {
    private val counter = AtomicLong(0)

    fun request(method: String, params: JSONObject = JSONObject()): JSONObject? {
        val socket = LocalSocket()
        return try {
            socket.connect(LocalSocketAddress(SOCKET_NAME, LocalSocketAddress.Namespace.ABSTRACT))
            socket.setSoTimeout(1500)
            val request = JSONObject().put("id", counter.incrementAndGet()).put("method", method).put("params", params)
            val writer = BufferedWriter(OutputStreamWriter(socket.outputStream))
            writer.write(request.toString()); writer.newLine(); writer.flush()
            val reader = BufferedReader(InputStreamReader(socket.inputStream))
            val line = reader.readLine() ?: return null
            JSONObject(line)
        } catch (_: Exception) {
            null
        } finally {
            try { socket.close() } catch (_: Exception) { }
        }
    }

    fun isAlive(): Boolean = request("ping")?.optBoolean("ok") == true

    fun stateData(response: JSONObject?): JSONObject? =
        if (response?.optBoolean("ok") == true) response.optJSONObject("data") else null
}

fun rootShell(command: String, timeoutSeconds: Long = 10): Pair<Int, String> = try {
    val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
    if (!process.waitFor(timeoutSeconds, java.util.concurrent.TimeUnit.SECONDS)) {
        process.destroy()
        Pair(-1, "timeout")
    } else {
        Pair(process.exitValue(), process.inputStream.bufferedReader().readText().trim())
    }
} catch (e: Exception) {
    Pair(-1, e.message ?: "su 执行失败")
}

object DaemonInstaller {
    private const val PKG = "com.x200s.smartgov.control"

    fun isRootAvailable(): Boolean = try {
        val (code, out) = rootShell("id")
        code == 0 && out.contains("uid=0")
    } catch (_: Exception) { false }

    fun serviceScript(): String = """
#!/system/bin/sh
APK_PATH=""
i=0
while [ ${'$'}i -lt 30 ]; do
  APK_PATH=${'$'}(pm path $PKG 2>/dev/null | head -n 1 | cut -d: -f2)
  [ -n "${'$'}APK_PATH" ] && break
  sleep 2
  i=${'$'}((${'$'}i + 1))
done
[ -z "${'$'}APK_PATH" ] && exit 0
mkdir -p /data/adb/x200s_control
nohup app_process -Djava.class.path="${'$'}APK_PATH" /system/bin com.x200s.smartgov.control.daemon.DaemonMain >> /data/adb/x200s_control/daemon.log 2>&1 &
""".trimIndent() + "\n"

    fun install(): String {
        if (!isRootAvailable()) return "没有 root：请先在 KernelSU 管理器给 X200s 调度授权"
        val script = serviceScript()
        val b64 = android.util.Base64.encodeToString(script.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
        val cmd = "mkdir -p /data/adb/x200s_control /data/adb/service.d && chmod 700 /data/adb/x200s_control && " +
            "echo $b64 | base64 -d > /data/adb/service.d/x200s_control.sh && chmod 755 /data/adb/service.d/x200s_control.sh && " +
            "sh /data/adb/service.d/x200s_control.sh"
        val (code, out) = rootShell(cmd, 20)
        return if (code == 0) "已安装调度守护" else "安装失败: $out"
    }

    fun startNow(): String {
        val (code, out) = rootShell("sh /data/adb/service.d/x200s_control.sh", 15)
        return if (code == 0) "已启动" else "启动失败: $out"
    }
}
